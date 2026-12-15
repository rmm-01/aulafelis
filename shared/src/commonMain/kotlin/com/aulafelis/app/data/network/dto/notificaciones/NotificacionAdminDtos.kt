package com.aulafelis.app.data.network.dto.notificaciones

import kotlinx.serialization.Serializable

@Serializable
data class NotificacionListaDto(
    val id: Int,
    val titulo: String,
    val mensaje: String,
    val tipo: String = "",
    val prioridad: String = "",
    val icono: String = "",
    val fechaInicio: String,
    val fechaFin: String,
    val actionUrl: String? = null,
    val actionText: String? = null,
    val dismissible: Boolean = true,
    val anio: Int = 0,
    val estado: Boolean = true,
    val creadoPor: String? = null,
    val fechaCreacion: String? = null,
    val fechaModificacion: String? = null,
    val rowVersion: String? = null,
    val destinatarioRol: String? = null,
    val destinatarioGrado: String? = null,
    val destinatarioSeccion: String? = null
)

@Serializable
data class CrearNotificacionRequest(
    val titulo: String,
    val mensaje: String,
    val tipo: String,
    val prioridad: String,
    val icono: String,
    val fechaInicio: String,
    val fechaFin: String,
    val actionUrl: String? = null,
    val actionText: String? = null,
    val dismissible: Boolean = true,
    val anio: Int,
    val destinatarioRol: String? = null,
    val destinatarioGrado: String? = null,
    val destinatarioSeccion: String? = null
)

@Serializable
data class ActualizarNotificacionRequest(
    val titulo: String,
    val mensaje: String,
    val tipo: String,
    val prioridad: String,
    val icono: String,
    val fechaInicio: String,
    val fechaFin: String,
    val actionUrl: String? = null,
    val actionText: String? = null,
    val dismissible: Boolean = true,
    val estado: Boolean,
    val anio: Int,
    val destinatarioRol: String? = null,
    val destinatarioGrado: String? = null,
    val destinatarioSeccion: String? = null,
    val rowVersion: String
)

@Serializable
data class NotificacionesEstadisticasDto(
    val total: Int = 0,
    val activas: Int = 0,
    val inactivas: Int = 0,
    val vigentesHoy: Int = 0
)
