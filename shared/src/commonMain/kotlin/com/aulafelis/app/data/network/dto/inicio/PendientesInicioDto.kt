package com.aulafelis.app.data.network.dto.inicio

import kotlinx.serialization.Serializable

// Widgets de Inicio: lo que el profesor tiene por calificar y lo que el estudiante tiene por
// entregar. Las fechas llegan como hora de pared de Perú sin offset.

/** `GET api/Calificacion/pendientes` — evaluaciones con estudiantes aún sin nota. */
@Serializable
data class CalificacionPendienteProfesorDto(
    val calificacionId: Int,
    val titulo: String,
    val cursoNombre: String,
    val horarioId: Int,
    val cursoId: Int? = null,
    val salonId: Int? = null,
    val numeroSemana: Int = 0,
    val fechaEvaluacion: String? = null,
    val totalEstudiantes: Int = 0,
    val sinNota: Int = 0
)

/** `GET api/Calificacion/por-congelarse` — evaluaciones cuya ventana de edición cierra pronto. */
@Serializable
data class PlazoCalificacionProfesorDto(
    val evaluacionId: Int,
    val titulo: String,
    val cursoNombre: String,
    val fechaLimiteEdicion: String,
    val horarioId: Int,
    val cursoId: Int? = null
)

/** `GET api/estudiantecurso/mis-tareas-pendientes` — tareas sin entregar. */
@Serializable
data class TareaPendienteEstudianteDto(
    val tareaId: Int,
    val titulo: String,
    val cursoNombre: String,
    val fechaLimite: String? = null,
    val horarioId: Int,
    val cursoId: Int? = null,
    val esNueva: Boolean = false
)

/** `GET api/estudiantecurso/mis-tareas-por-vencer` — tareas que vencen pronto. */
@Serializable
data class PlazoTareaEstudianteDto(
    val tareaId: Int,
    val titulo: String,
    val cursoNombre: String,
    val fechaLimite: String,
    val horarioId: Int,
    val cursoId: Int? = null
)
