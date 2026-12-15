package com.aulafelis.app.data.network.ktor

import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.MotivoCierreSesion
import com.aulafelis.app.core.session.SessionManager
import com.aulafelis.app.core.session.TokenStorage
import com.aulafelis.app.data.network.serialization.AulaFelisJson
import io.ktor.client.call.save
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.plugin
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable

/**
 * Qué hacer cuando el backend responde 401. Es el `TokenAuthenticator` de OkHttp convertido en
 * plugin de Ktor, y por eso ahora vive en `commonMain`.
 *
 * El original era un `okhttp3.Authenticator`, la única pieza de la cadena de red que seguía siendo
 * de Android: el engine Darwin de iOS no tiene ese concepto, así que el cierre ordenado de sesión
 * —lo que evita que la app quede zombie a las 3h— no existiría ahí. Como plugin, las dos
 * plataformas lo heredan del mismo código y de los mismos 12 tests.
 *
 * La lógica es la de antes, sin cambios de comportamiento:
 *
 * 1. **Ruta pública** (`login`, `refresh`, `recuperar/`) → se propaga. Un 401 ahí es "contraseña
 *    mala" u "OTP incorrecto", no una sesión caída; cerrarla mostraría "tu sesión expiró" a quien
 *    acaba de escribir mal la contraseña.
 * 2. **`errorCode` de identidad** (`AUTH_*_NOT_IDENTIFIED`) → se propaga. El backend usa 401 para
 *    "no pude resolver qué entidad eres para *este* recurso", que semánticamente es un 403 y solo
 *    afecta a esa pantalla. Caso real: un Director recibía 401 en `conversaciones/listar` con un
 *    token que daba 200 en `perfil` — y acababa expulsado al login recién logueado.
 * 3. **Ya reintentada** (lleva [HEADER_REINTENTO]) → cierra sesión. Corta el bucle.
 * 4. **Sin refresh token** → cierra sesión. Es el camino normal en móvil: `mobile/login` no emite
 *    refresh token, así que el JWT de 3h simplemente caduca (ver `ui/auth/auth.md`).
 * 5. **Con refresh token** → refresca y reintenta. Hoy inalcanzable, se conserva porque el
 *    endpoint existe.
 *
 * Un 401 **sin cuerpo** —el que emite el middleware JWT— no tiene `errorCode`, cae al paso 4 y
 * cierra sesión, que para ese caso es lo correcto.
 */
class ManejoSesion(
    private val tokenStorage: TokenStorage,
    private val sessionManager: SessionManager,
    /**
     * Pide un token nuevo a `POST /api/auth/refresh` y devuelve el JWT, o `null` si falló.
     *
     * Es un parámetro y no código de esta clase porque necesita un cliente HTTP **sin este
     * plugin**: refrescar con el cliente normal reentraría en el propio 401. Hoy nadie la
     * proporciona —no hay refresh token en móvil—, y el valor por defecto deja el paso 5 muerto
     * sin que eso cambie nada.
     */
    private val refrescar: suspend (refreshToken: String) -> String? = { null },
) {
    internal fun tokenActual(): String? = tokenStorage.getTokenSync()

    internal fun refreshToken(): String? = tokenStorage.getRefreshTokenSync()

    internal suspend fun intentarRefrescar(refreshToken: String): String? =
        try {
            refrescar(refreshToken)?.takeIf { it.isNotBlank() }?.also { tokenStorage.saveTokenSync(it) }
        } catch (e: Exception) {
            Log.w("SesionExpirada", "El refresh falló", e)
            null
        }

    /**
     * Distingue el token vencido (lo esperable a las 3h) del token revocado o inválido, para que
     * el aviso del login se corresponda con lo que pasó. La deduplicación de una ráfaga de 401 la
     * hace [SessionManager], no esta clase.
     */
    internal fun cerrarSesion() {
        val motivo = if (tokenStorage.tokenExpirado(margenMs = 0L)) {
            MotivoCierreSesion.EXPIRADA
        } else {
            MotivoCierreSesion.NO_AUTORIZADA
        }
        sessionManager.onSessionExpired(motivo)
    }
}

class ConfiguracionSesionExpirada {
    /**
     * Sin esto el plugin no hace nada. Es nulo por defecto para que los tests de red que solo
     * miran headers de salida puedan crear el cliente sin montar sesión.
     */
    var manejo: ManejoSesion? = null
}

/** Sentinela que marca una request ya reintentada; sin él, un refresh que no arregla nada cicla. */
internal const val HEADER_REINTENTO = "X-Retry-After-Refresh"

val SesionExpirada = createClientPlugin("SesionExpirada", ::ConfiguracionSesionExpirada) {
    val manejo = pluginConfig.manejo ?: return@createClientPlugin
    // El equivalente del `synchronized` del authenticator: varias pantallas cargando a la vez dan
    // una ráfaga de 401 y solo uno debe refrescar. `Mutex` y no un lock de la JVM, que no existe
    // en Kotlin/Native — y además aquí se puede suspender, cosa que `synchronized` no permite.
    val candado = Mutex()

    // Se intercepta en `HttpSend` y no en `onResponse` porque hay que poder **reenviar** la
    // request: `onResponse` solo observa.
    client.plugin(HttpSend).intercept { request ->
        val llamada = execute(request)
        if (llamada.response.status != HttpStatusCode.Unauthorized) return@intercept llamada

        val ruta = request.url.rutaCodificada()
        Log.w("SesionExpirada", "401 en: $ruta")

        if (RUTAS_PUBLICAS.any { ruta.contains(it, ignoreCase = true) }) {
            Log.w("SesionExpirada", "401 en ruta pública, se propaga sin cerrar sesión: $ruta")
            return@intercept llamada
        }

        // `save()` deja la respuesta en memoria para poder leerla dos veces: sin él, mirar el
        // cuerpo aquí se lo dejaría vacío a quien hizo la llamada. Es el `peekBody` de OkHttp.
        val guardada = llamada.save()

        errorCodeDe(guardada)?.let { codigo ->
            if (codigo in CODIGOS_NO_DE_SESION) {
                Log.w("SesionExpirada", "401 de identidad ($codigo) en $ruta — no es la sesión")
                return@intercept guardada
            }
        }

        if (request.headers[HEADER_REINTENTO] != null) {
            Log.w("SesionExpirada", "Ya reintentado, sesión caída por: $ruta")
            manejo.cerrarSesion()
            return@intercept guardada
        }

        val refreshToken = manejo.refreshToken() ?: run {
            Log.w("SesionExpirada", "Sin refreshToken para $ruta — sesión no renovable, cerrando")
            manejo.cerrarSesion()
            return@intercept guardada
        }

        val tokenNuevo = candado.withLock {
            // Si otra request ya refrescó mientras esta esperaba el candado, se reusa su token en
            // vez de pedir uno más.
            val vigente = manejo.tokenActual()
            val elQueSeUso = request.headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")
            if (vigente != null && vigente != elQueSeUso) vigente
            else manejo.intentarRefrescar(refreshToken)
        }

        if (tokenNuevo == null) {
            Log.w("SesionExpirada", "Refresh falló, sesión caída por: $ruta")
            manejo.cerrarSesion()
            return@intercept guardada
        }

        Log.w("SesionExpirada", "Token renovado, reintentando: $ruta")
        request.headers[HttpHeaders.Authorization] = "Bearer $tokenNuevo"
        request.headers[HEADER_REINTENTO] = "true"
        execute(request)
    }
}

/** Endpoints sin sesión: un 401 aquí es del formulario, no de la sesión. */
private val RUTAS_PUBLICAS = listOf(
    "api/auth/mobile/login",
    "api/auth/refresh",
    "api/auth/recuperar/",
)

/**
 * 401 que hablan del *recurso*, no de la sesión: el backend no logró resolver qué entidad eres
 * para ese endpoint concreto. Los lanza `BaseApiController.Require*Id()`. Deliberadamente no
 * incluye los `AUTH_TOKEN_*` ni los `AUTH_SESSION_*`, que sí son sesión caída.
 */
private val CODIGOS_NO_DE_SESION = setOf(
    "AUTH_USER_NOT_IDENTIFIED",
    "AUTH_ENTITY_NOT_IDENTIFIED",
    "AUTH_ESTUDIANTE_NOT_IDENTIFIED",
    "AUTH_PROFESOR_NOT_IDENTIFIED",
)

@Serializable
private data class ProblemDetailsMinimo(val errorCode: String? = null)

private suspend fun errorCodeDe(llamada: io.ktor.client.call.HttpClientCall): String? = try {
    llamada.response.bodyAsText()
        .takeIf { it.isNotBlank() }
        ?.let { AulaFelisJson.decodeFromString<ProblemDetailsMinimo>(it) }
        ?.errorCode
        ?.takeIf { it.isNotBlank() }
} catch (e: Exception) {
    Log.w("SesionExpirada", "No se pudo leer el errorCode del 401", e)
    null
}
