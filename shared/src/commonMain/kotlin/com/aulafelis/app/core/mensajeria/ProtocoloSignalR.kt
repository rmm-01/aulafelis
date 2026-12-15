package com.aulafelis.app.core.mensajeria

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * El formato de cable de SignalR, escrito a mano.
 *
 * No es ingeniería inversa: Microsoft publica la especificación del *hub protocol* y la versión 1
 * del formato JSON está congelada desde 2018. Lo que se depende de ella es exactamente lo mismo
 * que dependía la librería `com.microsoft.signalr` — solo que aquí cabe en `commonMain` y no
 * arrastra RxJava.
 *
 * Se puede escribir a mano porque este backend está en la configuración más simple posible:
 * `AddJsonProtocol` (no MessagePack, que sería un códec binario) y camelCase, que es lo que ya
 * esperan los DTOs. Y porque la app usa cinco mensajes en total: envía `JoinConversacion`,
 * `LeaveConversacion` y `SendTyping`, y recibe `NuevoMensaje` y `UserTyping`. Nada de streaming,
 * nada de invocaciones con valor de retorno.
 *
 * Todo lo de este archivo son funciones puras sobre `String`: es la parte donde viven los bugs de
 * un protocolo y la única que se puede cubrir con tests sin abrir un socket.
 */

/**
 * El separador de mensajes: `0x1E`, *record separator* en ASCII.
 *
 * Es la peculiaridad del protocolo. Un frame de WebSocket **no** equivale a un mensaje del hub:
 * el servidor puede meter varios en el mismo frame, o partir uno entre dos. Cada mensaje termina
 * en este byte, así que hay que acumular y cortar — de ahí [dividirFrames].
 */
const val SEPARADOR_SIGNALR = '\u001E'

/** Los `type` que usa el protocolo. Solo se manejan los que este hub emite. */
private const val TIPO_INVOCACION = 1
private const val TIPO_PING = 6
private const val TIPO_CIERRE = 7

/**
 * El primer mensaje tras abrir el socket. Hasta que el servidor conteste (con `{}` si acepta, o
 * con `{"error": "…"}` si no), la conexión no sirve para nada más.
 */
fun mensajeHandshake(): String =
    buildJsonObject {
        put("protocol", "json")
        put("version", 1)
    }.toString() + SEPARADOR_SIGNALR

/** Una llamada a un método del hub, sin esperar respuesta: el `send` de la librería. */
fun invocacion(metodo: String, vararg argumentos: Int): String =
    buildJsonObject {
        put("type", TIPO_INVOCACION)
        put("target", metodo)
        put(
            "arguments",
            buildJsonArray { argumentos.forEach { add(JsonPrimitive(it)) } },
        )
    }.toString() + SEPARADOR_SIGNALR

/**
 * El keep-alive. Va en las dos direcciones: el servidor lo manda cada 15s por defecto y espera
 * verlo de vuelta, o da la conexión por muerta a los 30s.
 */
val PING_SIGNALR: String = """{"type":$TIPO_PING}""" + SEPARADOR_SIGNALR

/** Lo que el servidor puede mandar, reducido a lo que esta app necesita distinguir. */
sealed interface MensajeHub {
    /** El handshake aceptado: un objeto vacío, sin `type`. */
    data object HandshakeOk : MensajeHub

    /** El handshake rechazado — típicamente por un protocolo o versión que el servidor no habla. */
    data class HandshakeError(val error: String) : MensajeHub

    data class Invocacion(val metodo: String, val argumentos: List<JsonElement>) : MensajeHub

    data object Ping : MensajeHub

    /**
     * El servidor cierra. [error] no nulo significa que no hay que reconectar sin arreglar algo
     * antes (token inválido, sin permiso); nulo es un cierre limpio.
     */
    data class Cierre(val error: String?) : MensajeHub

    /** Cualquier otro `type` del protocolo (completion, stream…): se ignora sin romper. */
    data object Ignorado : MensajeHub
}

/**
 * Corta el buffer acumulado en mensajes completos y devuelve lo que quedó a medias.
 *
 * Si el texto no termina en separador, el último trozo está incompleto y se devuelve como resto
 * para concatenarlo con lo que llegue después. Sin esto, un mensaje partido entre dos frames
 * —cosa que pasa con mensajes largos— se pierde y además corrompe el siguiente.
 */
fun dividirFrames(buffer: String): Pair<List<String>, String> {
    if (!buffer.contains(SEPARADOR_SIGNALR)) return emptyList<String>() to buffer
    val partes = buffer.split(SEPARADOR_SIGNALR)
    // `split` deja siempre un último elemento tras el separador final: es "" si el buffer estaba
    // completo, y el trozo a medias si no.
    val completos = partes.dropLast(1).filter { it.isNotBlank() }
    return completos to partes.last()
}

/**
 * Interpreta un mensaje ya separado. Nunca lanza: un JSON que no se entiende es
 * [MensajeHub.Ignorado], porque tirar la conexión por un mensaje raro es peor que saltárselo.
 */
fun interpretarMensaje(texto: String, parser: kotlinx.serialization.json.Json): MensajeHub = try {
    val objeto = parser.parseToJsonElement(texto).jsonObject
    when (objeto["type"]?.jsonPrimitive?.int) {
        // Sin `type` es la respuesta al handshake: `{}` si fue bien, `{"error": "..."}` si no.
        null -> objeto.errorDelHandshake()
        TIPO_INVOCACION -> objeto.aInvocacion()
        TIPO_PING -> MensajeHub.Ping
        TIPO_CIERRE -> MensajeHub.Cierre(objeto["error"]?.jsonPrimitive?.contentOrNull)
        else -> MensajeHub.Ignorado
    }
} catch (e: Exception) {
    MensajeHub.Ignorado
}

private fun JsonObject.errorDelHandshake(): MensajeHub =
    this["error"]?.jsonPrimitive?.contentOrNull
        ?.let { MensajeHub.HandshakeError(it) }
        ?: MensajeHub.HandshakeOk

private fun JsonObject.aInvocacion(): MensajeHub {
    val metodo = this["target"]?.jsonPrimitive?.contentOrNull ?: return MensajeHub.Ignorado
    val argumentos = this["arguments"]?.jsonArray?.toList().orEmpty()
    return MensajeHub.Invocacion(metodo, argumentos)
}

/**
 * Arma la URL del WebSocket a partir de la base HTTP y el `connectionToken` del negotiate.
 *
 * Dos detalles que el negotiate impone: el esquema pasa a `ws`/`wss`, y el token de conexión va
 * en el parámetro `id` — no es el JWT, es un identificador de sesión que el servidor acaba de
 * emitir y sin el cual el socket se rechaza.
 */
fun urlWebSocket(baseUrl: String, ruta: String, connectionToken: String): String {
    val base = baseUrl.trimEnd('/')
    val ws = when {
        base.startsWith("https://") -> "wss://" + base.removePrefix("https://")
        base.startsWith("http://") -> "ws://" + base.removePrefix("http://")
        else -> base
    }
    return "$ws/${ruta.trim('/')}?id=$connectionToken"
}

/**
 * La URL del transporte de respaldo. Es la misma del hub sobre HTTP normal: los tres verbos
 * (`POST` para enviar, `GET` para esperar, `DELETE` para cerrar) van contra esta.
 */
fun urlLongPolling(baseUrl: String, ruta: String, connectionToken: String): String =
    "${baseUrl.trimEnd('/')}/${ruta.trim('/')}?id=$connectionToken"
