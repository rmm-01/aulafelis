package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionActivaDto

interface NotificacionesApi {

    suspend fun getNotificacionesActivas(): RespuestaApi<ApiResponse<List<NotificacionActivaDto>>>
}
