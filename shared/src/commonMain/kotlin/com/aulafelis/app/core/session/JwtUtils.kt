package com.aulafelis.app.core.session

import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.serialization.AulaFelisJson
import kotlin.io.encoding.Base64
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/**
 * Decodifica el payload de un JWT sin validar la firma.
 *
 * Se usa solo para saber *cuándo* caduca el token y poder cerrar la sesión de forma
 * ordenada antes de que el backend empiece a responder 401 en todas las pantallas.
 * La validación real siempre la hace el servidor.
 */
object JwtUtils {

    private const val TAG = "JwtUtils"

    /**
     * Base64 url-safe sin padding, que es como los JWT codifican sus segmentos (RFC 7515).
     * `ABSENT_OPTIONAL` acepta tanto la forma sin `=` como con él: un emisor que sí lo ponga no
     * debería romper la lectura.
     */
    private val base64Jwt = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

    /** Duración del token en milisegundos (`exp - iat`), o null si no se puede leer. */
    fun duracionMs(token: String): Long? {
        val payload = payload(token) ?: return null
        val exp = payload["exp"] ?: return null
        val iat = payload["iat"] ?: return null
        if (exp <= 0L || iat <= 0L || exp <= iat) return null
        return (exp - iat) * 1000L
    }

    /**
     * Los claims numéricos del payload. Se devuelve un mapa plano en vez del `JsonObject` porque es
     * lo único que hace falta y evita que el tipo de kotlinx se filtre a quien llame.
     */
    private fun payload(token: String): Map<String, Long>? {
        return try {
            val partes = token.split(".")
            if (partes.size < 2) return null
            val json = base64Jwt.decode(partes[1]).decodeToString()
            AulaFelisJson.parseToJsonElement(json).jsonObject
                .mapNotNull { (clave, valor) ->
                    // `as?` y no `.jsonPrimitive`: ese accesor lanza ante un claim anidado (un
                    // objeto o un array), y un solo claim así descartaría el payload entero.
                    (valor as? JsonPrimitive)?.longOrNull?.let { clave to it }
                }
                .toMap()
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo decodificar el payload del JWT", e)
            null
        }
    }
}
