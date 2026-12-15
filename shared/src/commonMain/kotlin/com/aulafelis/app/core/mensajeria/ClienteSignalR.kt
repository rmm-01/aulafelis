package com.aulafelis.app.core.mensajeria

import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.PermisosStorage
import com.aulafelis.app.data.network.dto.mensajeria.MensajeDto
import com.aulafelis.app.data.network.serialization.AulaFelisJson
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/**
 * SignalR hablado directamente sobre Ktor, sin librería de cliente.
 *
 * Reemplaza a `ChatHubManager`, que usaba `com.microsoft.signalr` — Java puro, sin equivalente en
 * Kotlin/Native. Esa dependencia era el motivo de que [CanalChat] existiera como interfaz de
 * plataforma: en iOS habría que reescribir en Swift no solo el protocolo, sino el backoff de
 * reconexión y los cinco flujos que consume la UI. Al bajar aquí se escribe una vez.
 *
 * El backend no cambia ni una línea: sigue siendo el mismo `ChatHub` de ASP.NET. Lo único que se
 * asume de él es el protocolo JSON v1 (ver `ProtocoloSignalR.kt`), que es lo que `Program.cs`
 * configura con `AddJsonProtocol`.
 *
 * **Dos transportes, como la librería Java.** Se prefiere WebSocket y se cae a long polling si el
 * `negotiate` no lo ofrece. No es paranoia: Azure App Service trae los WebSockets desactivados por
 * defecto, y el frontend web ya fuerza long polling en producción (aunque por otro motivo — el
 * proxy de Netlify, que la app no atraviesa). Sin este fallback, la mensajería en vivo dependería
 * de una casilla del portal de Azure que nadie recuerda haber tocado.
 *
 * @param cliente el mismo [HttpClient] de la app, a propósito: así el `negotiate`, el socket y los
 *   polls llevan el `Authorization` que pone `defaultRequest`, y un 401 con el token vencido lo
 *   recoge el plugin `SesionExpirada` como en cualquier otra llamada.
 */
class ClienteSignalR(
    private val cliente: HttpClient,
    private val baseUrl: String,
    private val permisos: PermisosStorage,
    private val tokenActual: () -> String?,
    private val alcance: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : CanalChat {

    private val _mensajes = MutableSharedFlow<MensajeDto>(extraBufferCapacity = 64)
    override val mensajes: SharedFlow<MensajeDto> = _mensajes.asSharedFlow()

    private val _typing = MutableSharedFlow<TypingEvent>(extraBufferCapacity = 16)
    override val typing: SharedFlow<TypingEvent> = _typing.asSharedFlow()

    private val _conectado = MutableStateFlow(false)
    override val conectado: StateFlow<Boolean> = _conectado.asStateFlow()

    private val _reconectando = MutableStateFlow(false)
    override val reconectando: StateFlow<Boolean> = _reconectando.asStateFlow()

    private val _recienReconectado = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val recienReconectado: SharedFlow<Unit> = _recienReconectado.asSharedFlow()

    private var trabajo: Job? = null

    /**
     * Cómo mandar un mensaje por el transporte que esté activo. Es lo único que difiere entre
     * WebSocket y long polling desde fuera; todo lo demás —handshake, framing, despacho— es común.
     */
    private var enviarCrudo: (suspend (String) -> Unit)? = null

    /** Sobra de un frame anterior: un mensaje del hub puede llegar partido. */
    private var buffer = ""

    override fun conectar() {
        if (!tieneMensajeria()) {
            Log.w(TAG, "El usuario no tiene capability de mensajería, no se abre el hub")
            return
        }
        if (trabajo?.isActive == true) return
        trabajo = alcance.launch { bucleDeConexion() }
    }

    override fun desconectar() {
        trabajo?.cancel()
        trabajo = null
        enviarCrudo = null
        buffer = ""
        _conectado.value = false
        _reconectando.value = false
        huboConexionPrevia = false
    }

    override fun joinConversacion(id: Int) = enviar(invocacion("JoinConversacion", id))

    override fun leaveConversacion(id: Int) = enviar(invocacion("LeaveConversacion", id))

    override fun sendTyping(id: Int) = enviar(invocacion("SendTyping", id))

    private var huboConexionPrevia = false

    /**
     * Reconexión con el mismo backoff que traía la librería Java: hasta 10 intentos esperando
     * 0s, 2s, 5s, 10s, 30s y 60s (el último se repite). Se corta si ya no hay token — al cerrar
     * sesión, si no, la app seguiría llamando a un hub que la va a rechazar.
     */
    private suspend fun bucleDeConexion() {
        var intento = 0
        while (currentCoroutineContext().isActive && intento <= MAX_INTENTOS) {
            if (tokenActual() == null) {
                Log.w(TAG, "Sin token, se abandona la reconexión")
                return
            }

            val reintentar = try {
                abrirSesion()
            } catch (e: Exception) {
                Log.w(TAG, "El hub falló al conectar o se cayó", e)
                true
            } finally {
                _conectado.value = false
                enviarCrudo = null
                buffer = ""
            }
            if (!reintentar) {
                _reconectando.value = false
                return
            }

            if (huboConexionPrevia) _reconectando.value = true
            delay(RETARDOS[intento.coerceAtMost(RETARDOS.lastIndex)])
            intento++
        }
        Log.w(TAG, "Agotados los $MAX_INTENTOS intentos de reconexión")
        _reconectando.value = false
    }

    /**
     * Negocia, abre el transporte que toque y **suspende hasta que se cae**. Devuelve si conviene
     * reintentar: un cierre limpio del servidor o un handshake rechazado no se reintentan, porque
     * volver a intentarlo daría el mismo resultado.
     */
    private suspend fun abrirSesion(): Boolean {
        val negociacion = negociar() ?: return true
        val id = negociacion.connectionToken ?: negociacion.connectionId
        if (id.isNullOrBlank()) {
            Log.e(TAG, "El negotiate no devolvió connectionToken")
            return false
        }
        val transportes = negociacion.availableTransports.map { it.transport }
        return if (transportes.any { it.equals("WebSockets", ignoreCase = true) }) {
            sesionWebSocket(id)
        } else {
            Log.w(TAG, "El servidor no ofrece WebSockets ($transportes); se usa long polling")
            sesionLongPolling(id)
        }
    }

    private suspend fun sesionWebSocket(id: String): Boolean {
        var reintentar = true
        cliente.webSocket(
            urlString = urlWebSocket(baseUrl, RUTA_HUB, id),
            request = {
                // Sin esto el socket muere a los 60s: `HttpTimeout` está instalado para las
                // llamadas REST y su `requestTimeoutMillis` también aplica aquí, donde la request
                // *es* la conexión y dura lo que dure la sesión.
                timeout {
                    requestTimeoutMillis = Long.MAX_VALUE
                    socketTimeoutMillis = Long.MAX_VALUE
                }
            },
        ) {
            enviarCrudo = { texto -> send(Frame.Text(texto)) }
            send(Frame.Text(mensajeHandshake()))

            val latido = launch {
                while (isActive) {
                    delay(INTERVALO_PING_MS)
                    send(Frame.Text(PING_SIGNALR))
                }
            }

            for (frame in incoming) {
                if (frame !is Frame.Text) continue
                if (!procesarTexto(frame.readText())) {
                    reintentar = false
                    break
                }
            }
            latido.cancel()
        }
        return reintentar
    }

    /**
     * El transporte de respaldo: tres verbos sobre la misma URL. `POST` con el mensaje en el
     * cuerpo para enviar, `GET` que se queda colgado hasta que hay algo (o hasta el `PollTimeout`
     * de 20s que fija el backend, y entonces vuelve vacío), y `DELETE` para cerrar.
     */
    private suspend fun sesionLongPolling(id: String): Boolean {
        val url = urlLongPolling(baseUrl, RUTA_HUB, id)
        var reintentar = true
        try {
            enviarCrudo = { texto -> cliente.post(url) { setBody(texto) } }
            enviarCrudo?.invoke(mensajeHandshake())

            val latido = alcance.launch {
                while (currentCoroutineContext().isActive) {
                    delay(INTERVALO_PING_MS)
                    enviarCrudo?.invoke(PING_SIGNALR)
                }
            }

            try {
                while (currentCoroutineContext().isActive) {
                    val respuesta = cliente.get(url) {
                        // El poll dura lo que el servidor tarde en tener algo que decir; el
                        // timeout de 60s de las llamadas REST lo cortaría a mitad.
                        timeout { requestTimeoutMillis = TIMEOUT_POLL_MS }
                    }
                    // `expectSuccess = false` es global (ver AulaFelisHttpClient): un 404 no lanza,
                    // así que sin este chequeo un connectionId vencido responde vacío una y otra
                    // vez sin nunca fallar, y el poll gira sin espera — se midió en logcat a más
                    // de 800 requests/min contra Azure.
                    if (!respuesta.status.isSuccess()) {
                        Log.w(TAG, "El long polling devolvió ${respuesta.status}, se corta la sesión")
                        break
                    }
                    val cuerpo = respuesta.bodyAsText()
                    // Un poll vacío es lo normal: el servidor devuelve a los 20s para que ningún
                    // proxy corte la conexión por inactividad.
                    if (cuerpo.isEmpty()) continue
                    if (!procesarTexto(cuerpo)) {
                        reintentar = false
                        break
                    }
                }
            } finally {
                latido.cancel()
            }
        } finally {
            try {
                cliente.delete(url)
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo cerrar el long polling", e)
            }
        }
        return reintentar
    }

    /**
     * Acumula, corta por el separador y despacha. Devuelve `false` si hay que dejar de intentarlo.
     *
     * Es común a los dos transportes porque el framing es del protocolo, no del transporte: tanto
     * un frame de WebSocket como el cuerpo de un poll pueden traer varios mensajes o uno partido.
     */
    private suspend fun procesarTexto(texto: String): Boolean {
        buffer += texto
        val (completos, resto) = dividirFrames(buffer)
        buffer = resto
        for (mensaje in completos) {
            if (!procesar(interpretarMensaje(mensaje, AulaFelisJson))) return false
        }
        return true
    }

    private suspend fun procesar(mensaje: MensajeHub): Boolean = when (mensaje) {
        is MensajeHub.HandshakeOk -> {
            val veniaDeUnaCaida = _reconectando.value || huboConexionPrevia
            _conectado.value = true
            _reconectando.value = false
            // Los mensajes que llegaron con el hub caído no se reemiten: quien escucha esto
            // recarga por HTTP.
            if (veniaDeUnaCaida) _recienReconectado.emit(Unit)
            huboConexionPrevia = true
            true
        }

        is MensajeHub.HandshakeError -> {
            Log.e(TAG, "El servidor rechazó el handshake: ${mensaje.error}")
            false
        }

        is MensajeHub.Invocacion -> {
            despachar(mensaje)
            true
        }

        // El servidor manda el suyo cada 15s; el nuestro lo manda el latido.
        is MensajeHub.Ping -> true

        is MensajeHub.Cierre -> {
            Log.w(TAG, "El hub cerró la conexión: ${mensaje.error ?: "sin error"}")
            mensaje.error != null
        }

        is MensajeHub.Ignorado -> true
    }

    private suspend fun despachar(invocacion: MensajeHub.Invocacion) {
        val argumento = invocacion.argumentos.firstOrNull() ?: return
        try {
            when {
                invocacion.metodo.equals("NuevoMensaje", ignoreCase = true) ->
                    _mensajes.emit(AulaFelisJson.decodeFromJsonElement(MensajeDto.serializer(), argumento))

                invocacion.metodo.equals("UserTyping", ignoreCase = true) -> {
                    val crudo = AulaFelisJson.decodeFromJsonElement(TypingCrudo.serializer(), argumento)
                    _typing.emit(TypingEvent(crudo.conversacionId, crudo.nombre))
                }

                else -> Log.w(TAG, "Método del hub no manejado: ${invocacion.metodo}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo leer el argumento de ${invocacion.metodo}", e)
        }
    }

    /**
     * `POST /chathub/negotiate?negotiateVersion=1`. Devuelve el `connectionToken`, sin el cual el
     * transporte se rechaza — no es el JWT, es un identificador de sesión que el servidor acaba de
     * emitir. Se lee el cuerpo a mano en vez de con `body<T>()` porque un negotiate fallido puede
     * responder HTML (un proxy delante) y eso no debe lanzar.
     */
    private suspend fun negociar(): NegociacionDto? = try {
        val url = baseUrl.trimEnd('/') + "/" + RUTA_HUB.trim('/') + "/negotiate?negotiateVersion=1"
        AulaFelisJson.decodeFromString(NegociacionDto.serializer(), cliente.post(url).bodyAsText())
    } catch (e: Exception) {
        Log.w(TAG, "Falló el negotiate del hub", e)
        null
    }

    private fun tieneMensajeria(): Boolean =
        permisos.getCapabilities().any { it.lowercase() in CAPABILITIES_MENSAJERIA }

    /**
     * Las tres órdenes del interfaz no suspenden ni informan: si el transporte no está, se
     * descartan. La pantalla no depende de ellas —sigue leyendo por HTTP—, solo pierde el
     * refresco en vivo.
     */
    private fun enviar(texto: String) {
        val enviarAhora = enviarCrudo ?: return
        alcance.launch {
            try {
                enviarAhora(texto)
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo enviar al hub", e)
            }
        }
    }

    private companion object {
        const val TAG = "ClienteSignalR"
        const val RUTA_HUB = "chathub"
        const val INTERVALO_PING_MS = 15_000L
        const val TIMEOUT_POLL_MS = 90_000L
        const val MAX_INTENTOS = 10
        val RETARDOS = longArrayOf(0, 2_000, 5_000, 10_000, 30_000, 60_000)
        val CAPABILITIES_MENSAJERIA =
            setOf("mensajeria", "mensajeria_profesor_page_use", "mensajeria_estudiante_page_use")
    }
}

/** Lo que devuelve el `negotiate`, recortado a lo que se usa. */
@Serializable
internal data class NegociacionDto(
    val connectionId: String? = null,
    val connectionToken: String? = null,
    val negotiateVersion: Int = 0,
    val availableTransports: List<TransporteDto> = emptyList(),
)

@Serializable
internal data class TransporteDto(
    val transport: String = "",
    val transferFormats: List<String> = emptyList(),
)

/** El payload de `UserTyping`, que el hub arma inline y no tiene DTO propio en el backend. */
@Serializable
private data class TypingCrudo(
    val conversacionId: Int = 0,
    val dni: String = "",
    val nombre: String = "",
)
