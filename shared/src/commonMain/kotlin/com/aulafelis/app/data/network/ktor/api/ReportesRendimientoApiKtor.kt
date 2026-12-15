package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ReportesRendimientoApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoDto
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoEstudiantesDto
import com.aulafelis.app.data.network.dto.rendimiento.ReporteRendimientoPropioDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter

/** Implementación Ktor de [ReportesRendimientoApi]. Rutas verificadas por `ContratoKtorTest`. */
class ReportesRendimientoApiKtor(
    private val cliente: HttpClient,
) : ReportesRendimientoApi {

    override suspend fun getMiRendimiento(): RespuestaApi<ApiResponse<ReporteRendimientoPropioDto>> =
        cliente.get("api/reportesrendimiento/mi-rendimiento").aRespuesta()

    override suspend fun getPorCurso(
        cursoContenidoId: Int,
    ): RespuestaApi<ApiResponse<ReporteRendimientoDto>> =
        cliente.get("api/reportesrendimiento/curso/$cursoContenidoId").aRespuesta()

    override suspend fun getPorCursoEstudiantes(
        cursoContenidoId: Int,
    ): RespuestaApi<ApiResponse<ReporteRendimientoEstudiantesDto>> =
        cliente.get("api/reportesrendimiento/curso/$cursoContenidoId/estudiantes").aRespuesta()

    override suspend fun getInstitucional(
        sedeId: Int?,
        nivel: String?,
        periodoOrden: Int?,
    ): RespuestaApi<ApiResponse<List<ReporteRendimientoDto>>> =
        cliente.get("api/reportesrendimiento/institucional") {
            parameter("sedeId", sedeId)
            parameter("nivel", nivel)
            parameter("periodoOrden", periodoOrden)
        }.aRespuesta()
}
