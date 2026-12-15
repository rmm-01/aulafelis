package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.dto.notificaciones.NotificacionActivaDto

interface NotificacionesApi {

    suspend fun getNotificacionesActivas(): RespuestaApi<ApiResponse<List<NotificacionActivaDto>>>
}
