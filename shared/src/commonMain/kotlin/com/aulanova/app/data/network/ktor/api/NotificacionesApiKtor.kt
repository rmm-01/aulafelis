package com.aulanova.app.data.network.ktor.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.api.NotificacionesApi
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.dto.notificaciones.NotificacionActivaDto
import com.aulanova.app.data.network.ktor.aRespuesta
import io.ktor.client.HttpClient
import io.ktor.client.request.get

/** Implementación Ktor de [NotificacionesApi]. Rutas verificadas por `ContratoKtorTest`. */
class NotificacionesApiKtor(
    private val cliente: HttpClient,
) : NotificacionesApi {

    override suspend fun getNotificacionesActivas(): RespuestaApi<ApiResponse<List<NotificacionActivaDto>>> =
        cliente.get("api/sistema/notificaciones/activas").aRespuesta()
}
