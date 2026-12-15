package com.aulafelis.app.data.network.dto.sistema

import kotlinx.serialization.Serializable

@Serializable
data class EventoCalendarioDto(
    val id: Int,
    val titulo: String,
    val descripcion: String? = null,
    val tipo: String = "",
    val icono: String? = null,
    val fechaInicio: String,
    val fechaFin: String? = null,
    val hora: String? = null,
    val ubicacion: String? = null
)
