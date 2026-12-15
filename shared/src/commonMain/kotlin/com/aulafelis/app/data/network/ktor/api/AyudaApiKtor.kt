package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.AyudaApi
import com.aulafelis.app.data.network.dto.ayuda.*
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post

/** Implementación Ktor de [AyudaApi]. Rutas verificadas por `ContratoKtorTest`. */
class AyudaApiKtor(
    private val cliente: HttpClient,
) : AyudaApi {

    override suspend fun getFaqs(
        categoria: String?,
        q: String?,
    ): RespuestaApi<ApiResponse<List<FaqDto>>> =
        cliente.get("api/faq") {
            parameter("categoria", categoria)
            parameter("q", q)
        }.aRespuesta()

    override suspend fun getTicketTipos(): RespuestaApi<ApiResponse<List<TicketTipoDto>>> =
        cliente.get("api/tickets/tipos").aRespuesta()

    override suspend fun crearTicket(
        body: CrearTicketDto,
    ): RespuestaApi<ApiResponse<TicketDto>> =
        cliente.post("api/tickets") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun getMisTickets(): RespuestaApi<ApiResponse<List<TicketDto>>> =
        cliente.get("api/tickets/mios").aRespuesta()

    override suspend fun crearReporteSalud(
        body: CrearReporteSaludDto,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.post("api/salud-sede/reportes") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun getEstadoSaludSede(): RespuestaApi<ApiResponse<List<EstadoSaludSedeDto>>> =
        cliente.get("api/salud-sede/estado").aRespuesta()
}
