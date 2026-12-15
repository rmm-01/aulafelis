package com.aulanova.app.data.network.extensions

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.serialization.AulaNovaJson
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DuplicateNameMatchDto(
    @SerialName("codID") val codId: Int = 0,
    val dniPartial: String? = null,
    val grado: String? = null,
    val seccion: String? = null
)

@Serializable
data class ErrorDetails(
    val message: String,
    val code: String? = null,
    val duplicateMatch: DuplicateNameMatchDto? = null
)

@Serializable
private data class ProblemDetails(
    val detail: String? = null,
    val title: String? = null,
    // Formato viejo; aún lo usan unos pocos endpoints (p. ej. `auth/recuperar/resetear`).
    val mensaje: String? = null,
    val errorCode: String? = null,
    val duplicateMatch: DuplicateNameMatchDto? = null
)

/**
 * Resuelve el mensaje en cascada: `errorCode` del diccionario → `detail` → `title` → código HTTP.
 *
 * El cuerpo de error se lee mediante lambda porque [detallesDeError] lo consulta una sola vez y
 * solo si hace falta: en la mayoría de los casos basta el `errorCode` para resolver el mensaje.
 */
fun RespuestaApi<*>.errorDetails(): ErrorDetails =
    detallesDeError(code()) { errorBody }

fun RespuestaApi<*>.errorMessage(): String = errorDetails().message

/**
 * Igual que [errorMessage], pero si el backend no mandó ningún mensaje propio usa
 * [siNoHayDetalle] en vez del texto genérico del código HTTP. Para pantallas donde el genérico
 * confunde: en el login un 401 no es "Su sesión ha expirado".
 */
fun RespuestaApi<*>.errorMessage(siNoHayDetalle: String): String {
    val problem = try {
        errorBody?.takeIf { it.isNotBlank() }?.let { AulaNovaJson.decodeFromString<ProblemDetails>(it) }
    } catch (_: Exception) { null }
    return UiErrorCodes.resolveByCode(problem?.errorCode)
        ?: problem?.detail?.takeIf { it.isNotBlank() }
        ?: problem?.title?.takeIf { it.isNotBlank() }
        ?: problem?.mensaje?.takeIf { it.isNotBlank() }
        ?: siNoHayDetalle
}

private inline fun detallesDeError(codigo: Int, cuerpoError: () -> String?): ErrorDetails {
    val problem = try {
        val body = cuerpoError()
        if (!body.isNullOrBlank()) AulaNovaJson.decodeFromString<ProblemDetails>(body) else null
    } catch (_: Exception) { null }

    val message = UiErrorCodes.resolveByCode(problem?.errorCode)
        ?: problem?.detail?.takeIf { it.isNotBlank() }
        ?: problem?.title?.takeIf { it.isNotBlank() }
        ?: UiErrorCodes.resolveByHttpStatus(codigo)
        ?: "Error $codigo"

    return ErrorDetails(message = message, code = problem?.errorCode, duplicateMatch = problem?.duplicateMatch)
}
