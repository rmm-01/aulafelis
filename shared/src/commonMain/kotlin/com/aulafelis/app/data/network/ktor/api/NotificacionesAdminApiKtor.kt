package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.NotificacionesAdminApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.notificaciones.ActualizarNotificacionRequest
import com.aulafelis.app.data.network.dto.notificaciones.CrearNotificacionRequest
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionListaDto
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionesEstadisticasDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [NotificacionesAdminApi]. Rutas verificadas por `ContratoKtorTest`. */
class NotificacionesAdminApiKtor(
    private val cliente: HttpClient,
) : NotificacionesAdminApi {

    override suspend fun listar(
        anio: Int?,
        search: String?,
        tipo: String?,
        prioridad: String?,
        estado: Boolean?,
    ): RespuestaApi<ApiResponse<List<NotificacionListaDto>>> =
        cliente.get("api/sistema/notificaciones/admin/listar") {
            parameter("anio", anio)
            parameter("search", search)
            parameter("tipo", tipo)
            parameter("prioridad", prioridad)
            parameter("estado", estado)
        }.aRespuesta()

    override suspend fun getEstadisticas(
        anio: Int,
    ): RespuestaApi<ApiResponse<NotificacionesEstadisticasDto>> =
        cliente.get("api/sistema/notificaciones/admin/estadisticas") {
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun getDetalle(
        id: Int,
    ): RespuestaApi<ApiResponse<NotificacionListaDto>> =
        cliente.get("api/sistema/notificaciones/admin/$id").aRespuesta()

    override suspend fun crear(
        request: CrearNotificacionRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/sistema/notificaciones/admin/crear") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizar(
        id: Int,
        request: ActualizarNotificacionRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/sistema/notificaciones/admin/$id/actualizar") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/sistema/notificaciones/admin/$id/eliminar").aRespuesta()

    override suspend fun toggleEstado(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.patch("api/sistema/notificaciones/admin/$id/toggle").aRespuesta()
}
