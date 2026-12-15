package com.aulafelis.app.data.network.dto.salones

import kotlinx.serialization.Serializable

@Serializable
data class ProfesorSalonDetalleDto(
    val id: Int,
    val profesorId: Int,
    val profesorNombre: String? = null,
    val salonId: Int,
    val salonNombre: String? = null,
    val esTutor: Boolean = false,
    val estado: Boolean = true
)

@Serializable
data class AsignarProfesorSalonRequest(
    val profesorId: Int,
    val salonId: Int,
    val esTutor: Boolean = false
)

@Serializable
data class ActualizarProfesorSalonRequest(
    val salonId: Int,
    val esTutor: Boolean = false
)
