package com.aulafelis.app.data.network.dto.asistencia

import com.aulafelis.app.data.network.dto.horario.EstudianteHorarioItemDto
import kotlinx.serialization.Serializable

@Serializable
data class MiAsistenciaCursoResumenDto(
    val horarioId: Int = 0,
    val cursoNombre: String = "",
    val salonDescripcion: String = "",
    val totalPresente: Int = 0,
    val totalTarde: Int = 0,
    val totalFalto: Int = 0,
    val totalClases: Int = 0,
    val detalle: List<MiAsistenciaCursoItemDto> = emptyList()
)

@Serializable
data class MiAsistenciaCursoItemDto(
    val asistenciaCursoId: Int = 0,
    val fecha: String = "",
    val estado: String = "P",
    val justificacion: String? = null
)

/**
 * Respuesta discriminada de `GET .../mi-asistencia`: con un único curso activo viene [resumen]
 * poblado (ahorra el round-trip de mis-horarios + mi-asistencia); con 0 o varios, viene
 * [horarios] para que la UI caiga al selector manual — mismo criterio que usa el FE.
 */
@Serializable
data class MiAsistenciaResolucionDto(
    val resumen: MiAsistenciaCursoResumenDto? = null,
    val horarios: List<EstudianteHorarioItemDto>? = null
)
