package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.dto.sistema.ActualizarEventoRequest
import com.aulanova.app.data.network.dto.sistema.CrearEventoRequest
import com.aulanova.app.data.network.dto.sistema.EventoCalendarioDto
import com.aulanova.app.data.network.dto.sistema.EventoCalendarioListaDto
import com.aulanova.app.data.network.dto.sistema.EventosEstadisticasDto
import kotlinx.serialization.json.JsonElement

interface EventosCalendarioApi {

    suspend fun getEventosActivos(
        anio: Int,
    ): RespuestaApi<ApiResponse<List<EventoCalendarioDto>>>

    suspend fun listar(
        anio: Int? = null,
        search: String? = null,
        tipo: String? = null,
        estado: Boolean? = null,
    ): RespuestaApi<ApiResponse<List<EventoCalendarioListaDto>>>

    suspend fun getEstadisticas(
        anio: Int,
    ): RespuestaApi<ApiResponse<EventosEstadisticasDto>>

    suspend fun getDetalle(
        id: Int,
    ): RespuestaApi<ApiResponse<EventoCalendarioListaDto>>

    suspend fun crear(
        request: CrearEventoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun actualizar(
        id: Int,
        request: ActualizarEventoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun toggleEstado(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>
}
