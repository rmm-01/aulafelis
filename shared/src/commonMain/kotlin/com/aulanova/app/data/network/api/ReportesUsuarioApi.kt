package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.dto.sistema.CrearReporteUsuarioRequest
import com.aulanova.app.data.network.dto.sistema.ReporteUsuarioResponseDto

interface ReportesUsuarioApi {

    suspend fun crearReporte(
        body: CrearReporteUsuarioRequest,
    ): RespuestaApi<ApiResponse<ReporteUsuarioResponseDto>>
}
