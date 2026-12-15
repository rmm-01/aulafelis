package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.configuracion.ActualizarConfiguracionCalificacionRequest
import com.aulafelis.app.data.network.dto.configuracion.ConfiguracionCalificacionListDto
import com.aulafelis.app.data.network.dto.configuracion.CrearConfiguracionCalificacionRequest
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
