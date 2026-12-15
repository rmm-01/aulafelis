package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.ayuda.*
import com.aulafelis.app.data.network.dto.common.ApiResponse

interface AyudaAdminApi {

    suspend fun getFaqsAdmin(): RespuestaApi<ApiResponse<List<FaqAdminDto>>>

    suspend fun getFaqAdmin(
        id: Int,
    ): RespuestaApi<ApiResponse<FaqAdminDto>>

    suspend fun crearFaq(
        body: CrearFaqDto,
    ): RespuestaApi<ApiResponse<FaqAdminDto>>

    suspend fun actualizarFaq(
        id: Int,
        body: ActualizarFaqDto,
    ): RespuestaApi<ApiResponse<FaqAdminDto>>

    suspend fun eliminarFaq(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun getTicketsAdmin(
        estado: String? = null,
    ): RespuestaApi<ApiResponse<List<TicketAdminDto>>>

    suspend fun actualizarEstadoTicket(
        id: Int,
        body: ActualizarEstadoTicketDto,
    ): RespuestaApi<ApiResponse<TicketAdminDto>>

    suspend fun getTicketTiposAdmin(): RespuestaApi<ApiResponse<List<TicketTipoAdminDto>>>

    suspend fun crearTicketTipo(
        body: CrearTicketTipoDto,
    ): RespuestaApi<ApiResponse<TicketTipoAdminDto>>

    suspend fun actualizarTicketTipo(
        id: Int,
        body: ActualizarTicketTipoDto,
    ): RespuestaApi<ApiResponse<TicketTipoAdminDto>>

    suspend fun cambiarEstadoTicketTipo(
        id: Int,
        body: CambiarEstadoTicketTipoDto,
    ): RespuestaApi<ApiResponse<TicketTipoAdminDto>>
}
