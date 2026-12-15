package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.ayuda.*
import com.aulafelis.app.data.network.dto.common.ApiResponse

interface AyudaApi {

    suspend fun getFaqs(
        categoria: String? = null,
        q: String? = null,
    ): RespuestaApi<ApiResponse<List<FaqDto>>>

    suspend fun getTicketTipos(): RespuestaApi<ApiResponse<List<TicketTipoDto>>>

    suspend fun crearTicket(
        body: CrearTicketDto,
    ): RespuestaApi<ApiResponse<TicketDto>>

    suspend fun getMisTickets(): RespuestaApi<ApiResponse<List<TicketDto>>>

    suspend fun crearReporteSalud(
        body: CrearReporteSaludDto,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun getEstadoSaludSede(): RespuestaApi<ApiResponse<List<EstadoSaludSedeDto>>>
}
