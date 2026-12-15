package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.sistema.CrearReporteUsuarioRequest
import com.aulafelis.app.data.network.dto.sistema.ReporteUsuarioResponseDto

interface ReportesUsuarioApi {

    suspend fun crearReporte(
        body: CrearReporteUsuarioRequest,
    ): RespuestaApi<ApiResponse<ReporteUsuarioResponseDto>>
}
