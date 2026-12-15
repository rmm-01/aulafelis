package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.notificaciones.ActualizarNotificacionRequest
import com.aulafelis.app.data.network.dto.notificaciones.CrearNotificacionRequest
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionListaDto
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionesEstadisticasDto
import kotlinx.serialization.json.JsonElement

interface NotificacionesAdminApi {

    suspend fun listar(
        anio: Int? = null,
        search: String? = null,
        tipo: String? = null,
        prioridad: String? = null,
        estado: Boolean? = null,
    ): RespuestaApi<ApiResponse<List<NotificacionListaDto>>>

    suspend fun getEstadisticas(
        anio: Int,
    ): RespuestaApi<ApiResponse<NotificacionesEstadisticasDto>>

    suspend fun getDetalle(
        id: Int,
    ): RespuestaApi<ApiResponse<NotificacionListaDto>>

    suspend fun crear(
        request: CrearNotificacionRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun actualizar(
        id: Int,
        request: ActualizarNotificacionRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun toggleEstado(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>
}
