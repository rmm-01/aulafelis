package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.CierreAsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.CierreMensualListaDto
import com.aulafelis.app.data.network.dto.asistencia.CrearCierreMensualDto
import com.aulafelis.app.data.network.dto.asistencia.RegistroManualDto
import com.aulafelis.app.data.network.dto.asistencia.RevertirCierreMensualDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [CierreAsistenciaApi]. Rutas verificadas por `ContratoKtorTest`. */
class CierreAsistenciaApiKtor(
    private val cliente: HttpClient,
) : CierreAsistenciaApi {

    override suspend fun listarCierres(
        sedeId: Int?,
        anio: Int?,
    ): RespuestaApi<ApiResponse<List<CierreMensualListaDto>>> =
        cliente.get("api/cierre-asistencia") {
            parameter("sedeId", sedeId)
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun crearCierre(
        body: CrearCierreMensualDto,
    ): RespuestaApi<ApiResponse<CierreMensualListaDto>> =
        cliente.post("api/cierre-asistencia") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun revertirCierre(
        id: Int,
        body: RevertirCierreMensualDto,
    ): RespuestaApi<ApiResponse<CierreMensualListaDto>> =
        cliente.post("api/cierre-asistencia/$id/revertir") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun registrarManual(
        body: RegistroManualDto,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/asistencia/registrar") {
            cuerpo(body)
        }.aRespuesta()
}
