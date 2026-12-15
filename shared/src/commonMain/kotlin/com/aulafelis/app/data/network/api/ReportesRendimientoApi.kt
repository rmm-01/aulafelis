package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoDto
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoEstudiantesDto
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoPropioDto

interface ReportesRendimientoApi {

    suspend fun getMiRendimiento(): RespuestaApi<ApiResponse<ReporteRendimientoPropioDto>>

    suspend fun getPorCurso(
        cursoContenidoId: Int,
    ): RespuestaApi<ApiResponse<ReporteRendimientoDto>>

    suspend fun getPorCursoEstudiantes(
        cursoContenidoId: Int,
    ): RespuestaApi<ApiResponse<ReporteRendimientoEstudiantesDto>>

    suspend fun getInstitucional(
        sedeId: Int? = null,
        nivel: String? = null,
        periodoOrden: Int? = null,
    ): RespuestaApi<ApiResponse<List<ReporteRendimientoDto>>>
}
