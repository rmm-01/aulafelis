package com.aulafelis.app.data.network.dto.asistencia

import kotlinx.serialization.Serializable

// ─── Responses ───────────────────────────────────────────────────────────────

@Serializable
data class AsistenciaCursoFechaDto(
    val horarioId: Int = 0,
    val fecha: String = "",
    val cursoNombre: String = "",
    val salonDescripcion: String = "",
    // Distingue un registro guardado de verdad de la lista rellenada con "P" por defecto cuando
    // no hay nada persistido para horario+fecha.
    val tieneRegistros: Boolean = false,
    val estudiantes: List<AsistenciaCursoEstudianteDto> = emptyList()
)

@Serializable
data class AsistenciaCursoEstudianteDto(
    val estudianteId: Int = 0,
    val dni: String = "",
    val nombreCompleto: String = "",
    val estado: String = "P",
    val justificacion: String? = null
)

@Serializable
data class AsistenciaCursoResumenDto(
    val horarioId: Int = 0,
    val cursoNombre: String = "",
    val salonDescripcion: String = "",
    val totalClases: Int = 0,
    val estudiantes: List<AsistenciaCursoResumenEstudianteDto> = emptyList()
)

@Serializable
data class AsistenciaCursoResumenEstudianteDto(
    val estudianteId: Int = 0,
    val dni: String = "",
    val nombreCompleto: String = "",
    val totalPresente: Int = 0,
    val totalTarde: Int = 0,
    val totalFalto: Int = 0,
    val totalClases: Int = 0
)

// ─── Requests ────────────────────────────────────────────────────────────────

@Serializable
data class RegistrarAsistenciaCursoRequest(
    val fecha: String,
    val asistencias: List<AsistenciaCursoItemRequest>,
    // INV-AC10: fuera del día de horario el backend exige `esRecuperacion = true` y un motivo de
    // al menos 10 caracteres. En un día normal ignora ambos.
    val esRecuperacion: Boolean = false,
    val motivo: String? = null
)

@Serializable
data class AsistenciaCursoItemRequest(
    val estudianteId: Int,
    val estado: String,
    val justificacion: String? = null
)
