package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.NotificacionesApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionActivaDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import io.ktor.client.HttpClient
import io.ktor.client.request.get

/** Implementación Ktor de [NotificacionesApi]. Rutas verificadas por `ContratoKtorTest`. */
class NotificacionesApiKtor(
    private val cliente: HttpClient,
) : NotificacionesApi {

    override suspend fun getNotificacionesActivas(): RespuestaApi<ApiResponse<List<NotificacionActivaDto>>> =
        cliente.get("api/sistema/notificaciones/activas").aRespuesta()
}
