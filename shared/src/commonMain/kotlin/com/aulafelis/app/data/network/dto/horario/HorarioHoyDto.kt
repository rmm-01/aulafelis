package com.aulafelis.app.data.network.dto.horario

import kotlinx.serialization.Serializable

@Serializable
data class HorarioHoyItemDto(
    val horarioId: Int,
    val horaInicio: String,
    val horaFin: String,
    val cursoNombre: String,
    val salonId: Int = 0,
    val salonDescripcion: String = "",
    val profesorNombre: String? = null
)
