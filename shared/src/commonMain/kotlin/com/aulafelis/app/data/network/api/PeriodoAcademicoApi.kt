package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.configuracion.CerrarPeriodoResultDto
import com.aulafelis.app.data.network.dto.configuracion.CrearPeriodoRequest
import com.aulafelis.app.data.network.dto.configuracion.PeriodoAcademicoDto
import kotlinx.serialization.json.JsonElement

interface PeriodoAcademicoApi {

    suspend fun listarPorAnio(
        anio: Int,
    ): RespuestaApi<ApiResponse<List<PeriodoAcademicoDto>>>

    suspend fun crear(
        request: CrearPeriodoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun cerrar(
        id: Int,
    ): RespuestaApi<ApiResponse<CerrarPeriodoResultDto>>
}
