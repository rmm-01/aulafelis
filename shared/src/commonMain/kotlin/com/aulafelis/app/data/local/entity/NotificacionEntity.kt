package com.aulafelis.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Clock

@Entity(tableName = "notificacion")
data class NotificacionEntity(
    @PrimaryKey val id: Int,
    val titulo: String,
    val mensaje: String,
    val tipo: String = "",
    val prioridad: String = "",
    val icono: String = "",
    val actionUrl: String? = null,
    val actionText: String? = null,
    val dismissible: Boolean = false,
    val lastSync: Long = Clock.System.now().toEpochMilliseconds()
)
