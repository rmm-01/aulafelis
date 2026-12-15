package com.aulafelis.app.data.network.dto.cursos

import kotlinx.serialization.Serializable

@Serializable
data class CursoListaDto(
    val id: Int,
    val nombre: String,
    val estado: Boolean = true,
    val usuarioReg: String? = null,
    val fechaReg: String? = null,
    val usuarioMod: String? = null,
    val fechaMod: String? = null,
    val grados: List<GradoSimpleDto> = emptyList(),
    val rowVersion: String? = null
)

@Serializable
data class GradoSimpleDto(
    val id: Int,
    val nombre: String
)

@Serializable
data class CursosEstadisticasDto(
    val totalCursos: Int = 0,
    val cursosActivos: Int = 0,
    val cursosInactivos: Int = 0
)

@Serializable
data class CrearCursoRequest(
    val nombre: String,
    val gradosIds: List<Int> = emptyList()
)

@Serializable
data class ActualizarCursoRequest(
    val nombre: String,
    val estado: Boolean,
    val gradosIds: List<Int> = emptyList(),
    val rowVersion: String = ""
)

@Serializable
data class CursoToggleResultDto(
    val estado: Boolean,
    val rowVersion: String = ""
)

@Serializable
data class CursoCompletitudDto(
    val cursoId: Int,
    val cursoNombre: String = "",
    val tieneHorario: Boolean = false,
    val tieneProfesorAsignado: Boolean = false,
    val cantidadConflictos: Int = 0,
    val horarios: List<HorarioCompletitudDto> = emptyList()
)

@Serializable
data class HorarioCompletitudDto(
    val horarioId: Int,
    val salonId: Int = 0,
    val salonNombre: String = "",
    val modoAsignacion: String = "",
    val profesorId: Int? = null,
    val profesorNombre: String? = null,
    val tieneConflicto: Boolean = false
)
