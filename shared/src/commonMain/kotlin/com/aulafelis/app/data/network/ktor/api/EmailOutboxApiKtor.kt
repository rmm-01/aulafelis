package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.EmailOutboxApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaSinCorreoDto
import com.aulafelis.app.data.network.dto.asistencia.EmailOutboxListaDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.ktor.aRespuesta
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter

/** Implementación Ktor de [EmailOutboxApi]. Rutas verificadas por `ContratoKtorTest`. */
class EmailOutboxApiKtor(
    private val cliente: HttpClient,
) : EmailOutboxApi {

    override suspend fun getAsistenciasSinCorreo(
        fecha: String?,
        estudianteId: Int?,
    ): RespuestaApi<ApiResponse<List<AsistenciaSinCorreoDto>>> =
        cliente.get("api/sistema/email-outbox/asistencias-sin-correo") {
            parameter("fecha", fecha)
            parameter("estudianteId", estudianteId)
        }.aRespuesta()

    override suspend fun getEmailOutboxLista(
        estudianteId: Int?,
        page: Int,
        pageSize: Int,
        tipo: String?,
        estado: String?,
        desde: String?,
        hasta: String?,
        search: String?,
    ): RespuestaApi<ApiResponse<List<EmailOutboxListaDto>>> =
        cliente.get("api/sistema/email-outbox/listar") {
            parameter("estudianteId", estudianteId)
            parameter("page", page)
            parameter("pageSize", pageSize)
            parameter("tipo", tipo)
            parameter("estado", estado)
            parameter("desde", desde)
            parameter("hasta", hasta)
            parameter("search", search)
        }.aRespuesta()
}
