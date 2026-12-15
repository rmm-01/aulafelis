package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.VideoconferenciaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.videoconferencia.SetHabilitacionSalaRequest
import com.aulafelis.app.data.network.dto.videoconferencia.SolicitarExcepcionVideoconferenciaRequest
import com.aulafelis.app.data.network.dto.videoconferencia.VideoTokenDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put

/** Implementación Ktor de [VideoconferenciaApi]. Rutas verificadas por `ContratoKtorTest`. */
class VideoconferenciaApiKtor(
    private val cliente: HttpClient,
) : VideoconferenciaApi {

    override suspend fun getToken(
        roomName: String,
    ): RespuestaApi<VideoTokenDto> =
        cliente.get("api/videoconferencia/token") {
            parameter("roomName", roomName)
        }.aRespuesta()

    override suspend fun getTokenConExcepcion(
        roomName: String,
        motivo: String,
    ): RespuestaApi<VideoTokenDto> =
        cliente.post("api/videoconferencia/token/excepcion") {
            cuerpo(SolicitarExcepcionVideoconferenciaRequest(roomName, motivo))
        }.aRespuesta()

    override suspend fun setHabilitacion(
        horarioId: Int,
        habilitada: Boolean,
        desde: String?,
        hasta: String?,
        motivo: String?,
    ): RespuestaApi<ApiResponse<Boolean>> =
        cliente.put("api/videoconferencia/$horarioId/habilitacion") {
            cuerpo(SetHabilitacionSalaRequest(habilitada, desde, hasta, motivo))
        }.aRespuesta()

    override suspend fun registrarPresencia(
        horarioId: Int,
    ): RespuestaApi<ApiResponse<Boolean>> =
        cliente.post("api/videoconferencia/$horarioId/presencia").aRespuesta()
}
