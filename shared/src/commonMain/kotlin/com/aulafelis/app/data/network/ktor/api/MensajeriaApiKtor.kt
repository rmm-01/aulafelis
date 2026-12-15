package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.MensajeriaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionDetalleDto
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionListDto
import com.aulafelis.app.data.network.dto.mensajeria.CrearConversacionDto
import com.aulafelis.app.data.network.dto.mensajeria.DestinatariosDisponiblesDto
import com.aulafelis.app.data.network.dto.mensajeria.EnviarMensajeDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [MensajeriaApi]. Rutas verificadas por `ContratoKtorTest`. */
class MensajeriaApiKtor(
    private val cliente: HttpClient,
) : MensajeriaApi {

    override suspend fun listarConversaciones(
        horarioId: Int?,
    ): RespuestaApi<ApiResponse<List<ConversacionListDto>>> =
        cliente.get("api/conversaciones/listar") {
            parameter("horarioId", horarioId)
        }.aRespuesta()

    override suspend fun getConversacion(
        id: Int,
    ): RespuestaApi<ApiResponse<ConversacionDetalleDto>> =
        cliente.get("api/conversaciones/$id").aRespuesta()

    override suspend fun getDestinatarios(): RespuestaApi<ApiResponse<DestinatariosDisponiblesDto>> =
        cliente.get("api/conversaciones/destinatarios").aRespuesta()

    override suspend fun crearConversacion(
        body: CrearConversacionDto,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/conversaciones/crear") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun enviarMensaje(
        body: EnviarMensajeDto,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/conversaciones/mensaje") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun marcarLeido(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.put("api/conversaciones/$id/leido").aRespuesta()
}
