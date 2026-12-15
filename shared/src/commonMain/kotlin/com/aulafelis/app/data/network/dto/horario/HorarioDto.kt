package com.aulafelis.app.data.network.dto.horario

import kotlinx.serialization.Serializable

@Serializable
data class HorarioItemDto(
    val id: Int,
    val cursoId: Int? = null,
    val cursoNombre: String,
    val profesorId: Int? = null,
    val profesorNombre: String? = null,
    val salonId: Int? = null,
    val salonDescripcion: String = "",
    val grado: String? = null,
    val seccion: String? = null,
    val aula: String? = null,
    val estado: Boolean = true,
    val cantidadEstudiantes: Int = 0,
    // DB usa Sunday=7; aplicar fixDayOfWeek antes de usar
    val diaSemana: Int,
    val horaInicio: String,
    val horaFin: String,
    val anio: Int? = null,
    val rowVersion: String? = null,
    val estudiantesDisponiblesSalon: Int? = null,
    val validationStatus: String? = null,
    // Deny-by-default: sin fila en VideoconferenciaHabilitacion, el backend la trata como no
    // habilitada — mismo criterio conservador si el campo no llegara.
    val habilitada: Boolean = false,
    // Videoconferencia fuera de horario: true si la sala está abierta a estudiantes ahora mismo
    // (profesor presente o intervalo vigente). Lo calcula el backend; la presencia solo la conoce él.
    val aperturaFueraDeHorario: Boolean = false,
    val aperturaDesde: String? = null,
    val aperturaHasta: String? = null
)

@Serializable
data class HorarioCreateRequest(
    val diaSemana: Int,
    val horaInicio: String,
    val horaFin: String,
    val salonId: Int,
    val cursoId: Int
)

@Serializable
data class HorarioUpdateRequest(
    val id: Int,
    val diaSemana: Int,
    val horaInicio: String,
    val horaFin: String,
    val salonId: Int,
    val cursoId: Int,
    val rowVersion: String
)

// Para el endpoint del estudiante: /api/estudiantecurso/mis-horarios
@Serializable
data class EstudianteHorarioItemDto(
    val id: Int,
    val salonId: Int = 0,
    val salonDescripcion: String = "",
    val cursoId: Int = 0,
    val cursoNombre: String,
    val profesorNombreCompleto: String? = null,
    val diaSemana: Int,
    val horaInicio: String,
    val horaFin: String,
    val cantidadEstudiantes: Int = 0,
    val habilitada: Boolean = false,
    // Videoconferencia fuera de horario: true si la sala está abierta a estudiantes ahora mismo
    // (profesor presente o intervalo vigente). Lo calcula el backend; la presencia solo la conoce él.
    val aperturaFueraDeHorario: Boolean = false,
    val aperturaDesde: String? = null,
    val aperturaHasta: String? = null
)

@Serializable
data class ProfesorCandidatoDto(
    val id: Int,
    val nombre: String = "",
    val apellidos: String = "",
    val dni: String = "",
    val estado: Boolean = true
)

@Serializable
data class EstudianteDisponibleDto(
    val id: Int,
    val dni: String = "",
    val nombreCompleto: String = ""
)
