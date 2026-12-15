package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.PeriodoAcademicoApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.configuracion.CerrarPeriodoResultDto
import com.aulafelis.app.data.network.dto.configuracion.CrearPeriodoRequest
import com.aulafelis.app.data.network.dto.configuracion.PeriodoAcademicoDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [PeriodoAcademicoApi]. Rutas verificadas por `ContratoKtorTest`. */
class PeriodoAcademicoApiKtor(
    private val cliente: HttpClient,
) : PeriodoAcademicoApi {

    override suspend fun listarPorAnio(
        anio: Int,
    ): RespuestaApi<ApiResponse<List<PeriodoAcademicoDto>>> =
        cliente.get("api/periodoacademico/anio/$anio").aRespuesta()

    override suspend fun crear(
        request: CrearPeriodoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/periodoacademico") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun cerrar(
        id: Int,
    ): RespuestaApi<ApiResponse<CerrarPeriodoResultDto>> =
        cliente.put("api/periodoacademico/$id/cerrar").aRespuesta()
}
