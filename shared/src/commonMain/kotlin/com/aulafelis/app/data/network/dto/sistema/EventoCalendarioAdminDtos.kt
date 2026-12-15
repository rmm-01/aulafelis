package com.aulafelis.app.data.network.dto.sistema

import kotlinx.serialization.Serializable

@Serializable
data class EventoCalendarioListaDto(
    val id: Int,
    val titulo: String,
    val descripcion: String = "",
    val tipo: String = "",
    val icono: String = "",
    val fechaInicio: String,
    val fechaFin: String? = null,
    val hora: String? = null,
    val ubicacion: String? = null,
    val anio: Int = 0,
    val estado: Boolean = true,
    val creadoPor: String? = null,
    val fechaCreacion: String? = null,
    val fechaModificacion: String? = null,
    val rowVersion: String? = null
)

@Serializable
data class CrearEventoRequest(
    val titulo: String,
    val descripcion: String,
    val tipo: String,
    val icono: String,
    val fechaInicio: String,
    val fechaFin: String? = null,
    val hora: String? = null,
    val ubicacion: String? = null,
    val anio: Int
)

@Serializable
data class ActualizarEventoRequest(
    val titulo: String,
    val descripcion: String,
    val tipo: String,
    val icono: String,
    val fechaInicio: String,
    val fechaFin: String? = null,
    val hora: String? = null,
    val ubicacion: String? = null,
    val estado: Boolean,
    val anio: Int,
    val rowVersion: String
)

@Serializable
data class EventosEstadisticasDto(
    val total: Int = 0,
    val activos: Int = 0,
    val inactivos: Int = 0,
    val proximosMes: Int = 0
)
