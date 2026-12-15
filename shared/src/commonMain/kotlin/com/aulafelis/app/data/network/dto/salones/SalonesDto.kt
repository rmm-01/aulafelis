package com.aulafelis.app.data.network.dto.salones

import kotlinx.serialization.Serializable

@Serializable
data class SalonListDto(
    val salonId: Int,
    val gradoId: Int,
    val grado: String,
    val gradoOrden: Int = 0,
    val seccionId: Int,
    val seccion: String,
    val sedeId: Int,
    val sede: String,
    val nombreSalon: String,
    val anio: Int,
    val estado: Boolean = true,
    val totalProfesores: Int = 0,
    val totalEstudiantes: Int = 0,
    val tutorNombre: String? = null
)

@Serializable
data class GradoConSeccionesDto(
    val id: Int,
    val nombre: String,
    val secciones: List<SeccionDto> = emptyList()
)

@Serializable
data class SeccionDto(
    val id: Int,
    val nombre: String
)

@Serializable
data class CrearSalonRequest(
    val gradoId: Int,
    val seccionId: Int,
    val sedeId: Int,
    val anio: Int
)

@Serializable
data class ActualizarSalonRequest(
    val gradoId: Int,
    val seccionId: Int,
    val sedeId: Int,
    val anio: Int
)
