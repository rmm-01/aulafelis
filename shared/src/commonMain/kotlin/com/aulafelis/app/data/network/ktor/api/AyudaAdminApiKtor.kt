package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.AyudaAdminApi
import com.aulafelis.app.data.network.dto.ayuda.*
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put

/** Implementación Ktor de [AyudaAdminApi]. Rutas verificadas por `ContratoKtorTest`. */
class AyudaAdminApiKtor(
    private val cliente: HttpClient,
) : AyudaAdminApi {

    override suspend fun getFaqsAdmin(): RespuestaApi<ApiResponse<List<FaqAdminDto>>> =
        cliente.get("api/admin/faq").aRespuesta()

    override suspend fun getFaqAdmin(
        id: Int,
    ): RespuestaApi<ApiResponse<FaqAdminDto>> =
        cliente.get("api/admin/faq/$id").aRespuesta()

    override suspend fun crearFaq(
        body: CrearFaqDto,
    ): RespuestaApi<ApiResponse<FaqAdminDto>> =
        cliente.post("api/admin/faq") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun actualizarFaq(
        id: Int,
        body: ActualizarFaqDto,
    ): RespuestaApi<ApiResponse<FaqAdminDto>> =
        cliente.put("api/admin/faq/$id") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun eliminarFaq(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/admin/faq/$id").aRespuesta()

    override suspend fun getTicketsAdmin(
        estado: String?,
    ): RespuestaApi<ApiResponse<List<TicketAdminDto>>> =
        cliente.get("api/admin/tickets") {
            parameter("estado", estado)
        }.aRespuesta()

    override suspend fun actualizarEstadoTicket(
        id: Int,
        body: ActualizarEstadoTicketDto,
    ): RespuestaApi<ApiResponse<TicketAdminDto>> =
        cliente.patch("api/admin/tickets/$id/estado") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun getTicketTiposAdmin(): RespuestaApi<ApiResponse<List<TicketTipoAdminDto>>> =
        cliente.get("api/admin/ticket-tipos").aRespuesta()

    override suspend fun crearTicketTipo(
        body: CrearTicketTipoDto,
    ): RespuestaApi<ApiResponse<TicketTipoAdminDto>> =
        cliente.post("api/admin/ticket-tipos") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun actualizarTicketTipo(
        id: Int,
        body: ActualizarTicketTipoDto,
    ): RespuestaApi<ApiResponse<TicketTipoAdminDto>> =
        cliente.put("api/admin/ticket-tipos/$id") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun cambiarEstadoTicketTipo(
        id: Int,
        body: CambiarEstadoTicketTipoDto,
    ): RespuestaApi<ApiResponse<TicketTipoAdminDto>> =
        cliente.patch("api/admin/ticket-tipos/$id/estado") {
            cuerpo(body)
        }.aRespuesta()
}
