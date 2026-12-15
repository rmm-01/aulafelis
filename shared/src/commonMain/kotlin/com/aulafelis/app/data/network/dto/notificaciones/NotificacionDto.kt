package com.aulafelis.app.data.network.dto.notificaciones

import kotlinx.serialization.Serializable

@Serializable
data class NotificacionActivaDto(
    val id: Int,
    val titulo: String,
    val mensaje: String,
    val tipo: String = "",
    val prioridad: String = "",
    val icono: String = "",
    val actionUrl: String? = null,
    val actionText: String? = null,
    val dismissible: Boolean = false
)
