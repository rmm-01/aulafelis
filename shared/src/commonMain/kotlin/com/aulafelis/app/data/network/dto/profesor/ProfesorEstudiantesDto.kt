package com.aulafelis.app.data.network.dto.profesor

import kotlinx.serialization.Serializable

@Serializable
data class ProfesorMisSalonesConEstudiantesDto(
    val salones: List<ProfesorSalonConEstudiantesDto> = emptyList(),
    val totalEstudiantes: Int = 0,
    val totalSalones: Int = 0
)

@Serializable
data class ProfesorSalonConEstudiantesDto(
    val salonId: Int,
    val grado: String = "",
    val seccion: String = "",
    val nombreSalon: String = "",
    val anio: Int = 0,
    val esTutor: Boolean = false,
    val cantidadEstudiantes: Int = 0,
    val estudiantes: List<ProfesorEstudianteSalonDto> = emptyList()
)

@Serializable
data class ProfesorEstudianteSalonDto(
    val estudianteId: Int,
    val dni: String = "",
    val nombreCompleto: String = ""
)

@Serializable
data class ProfesorEstudianteDetalleDto(
    val id: Int,
    val dni: String = "",
    val nombres: String = "",
    val apellidos: String = "",
    val nombreCompleto: String = "",
    val estado: Boolean = true,
    val grado: String? = null,
    val seccion: String? = null,
    val sedeNombre: String? = null,
    val nombreApoderado: String? = null,
    val telefonoApoderado: String? = null,
    val correoApoderado: String? = null,
    val fechaNacimiento: String? = null,
    val salonesAsignados: List<ProfesorSalonAsignadoDto> = emptyList()
)

@Serializable
data class ProfesorSalonAsignadoDto(
    val salonId: Int,
    val nombreSalon: String = "",
    val anio: Int = 0
)
