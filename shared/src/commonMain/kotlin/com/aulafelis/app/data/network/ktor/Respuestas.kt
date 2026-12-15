package com.aulafelis.app.data.network.ktor

import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.RespuestaApi
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess

/**
 * Convierte la respuesta de Ktor en el [RespuestaApi] que esperan repositorios y ViewModels.
 *
 * En el camino de error se lee el cuerpo como texto sin intentar deserializarlo: un 500 puede
 * devolver HTML de proxy o un `ProblemDetails`, y quien decide cómo interpretarlo es
 * `errorDetails()`, no este puente.
 *
 * `Unit` se atiende aparte porque no hay nada que deserializar: los endpoints que devuelven 204
 * (o 200 con cuerpo vacío) harían fallar a ContentNegotiation por falta de contenido.
 */
suspend inline fun <reified T> HttpResponse.aRespuesta(): RespuestaApi<T> {
    if (!status.isSuccess()) {
        val cuerpo = try {
            bodyAsText()
        } catch (e: Exception) {
            Log.w("Respuestas", "No se pudo leer el cuerpo del error ${status.value}", e)
            null
        }
        return RespuestaApi.error(status.value, cuerpo)
    }
    @Suppress("UNCHECKED_CAST")
    if (T::class == Unit::class) return RespuestaApi.exito(Unit as T, status.value)
    return RespuestaApi.exito(body(), status.value)
}
