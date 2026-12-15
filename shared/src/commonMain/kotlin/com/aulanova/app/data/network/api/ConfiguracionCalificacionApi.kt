package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.dto.configuracion.ActualizarConfiguracionCalificacionRequest
import com.aulanova.app.data.network.dto.configuracion.ConfiguracionCalificacionListDto
import com.aulanova.app.data.network.dto.configuracion.CrearConfiguracionCalificacionRequest
import kotlinx.serialization.json.JsonElement

interface ConfiguracionCalificacionApi {

    suspend fun getPorNivel(
        nivel: String,
        anio: Int,
    ): RespuestaApi<ApiResponse<ConfiguracionCalificacionListDto>>

    suspend fun listarPorAnio(
        anio: Int,
    ): RespuestaApi<ApiResponse<List<ConfiguracionCalificacionListDto>>>

    suspend fun crear(
        request: CrearConfiguracionCalificacionRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun actualizar(
        id: Int,
        request: ActualizarConfiguracionCalificacionRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>
}
