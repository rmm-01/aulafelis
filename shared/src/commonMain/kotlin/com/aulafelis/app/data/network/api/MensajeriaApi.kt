package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionDetalleDto
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionListDto
import com.aulafelis.app.data.network.dto.mensajeria.CrearConversacionDto
import com.aulafelis.app.data.network.dto.mensajeria.DestinatariosDisponiblesDto
import com.aulafelis.app.data.network.dto.mensajeria.EnviarMensajeDto
import kotlinx.serialization.json.JsonElement

interface MensajeriaApi {

    suspend fun listarConversaciones(
        horarioId: Int? = null,
    ): RespuestaApi<ApiResponse<List<ConversacionListDto>>>

    suspend fun getConversacion(
        id: Int,
    ): RespuestaApi<ApiResponse<ConversacionDetalleDto>>

    suspend fun getDestinatarios(): RespuestaApi<ApiResponse<DestinatariosDisponiblesDto>>

    suspend fun crearConversacion(
        body: CrearConversacionDto,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun enviarMensaje(
        body: EnviarMensajeDto,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun marcarLeido(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>
}
