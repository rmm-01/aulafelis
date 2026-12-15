package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ReportesUsuarioApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.sistema.CrearReporteUsuarioRequest
import com.aulafelis.app.data.network.dto.sistema.ReporteUsuarioResponseDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.post

/** Implementación Ktor de [ReportesUsuarioApi]. Rutas verificadas por `ContratoKtorTest`. */
class ReportesUsuarioApiKtor(
    private val cliente: HttpClient,
) : ReportesUsuarioApi {

    override suspend fun crearReporte(
        body: CrearReporteUsuarioRequest,
    ): RespuestaApi<ApiResponse<ReporteUsuarioResponseDto>> =
        cliente.post("api/sistema/reportes-usuario") {
            cuerpo(body)
        }.aRespuesta()
}
