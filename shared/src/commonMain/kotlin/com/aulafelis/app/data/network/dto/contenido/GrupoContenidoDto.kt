package com.aulafelis.app.data.network.dto.contenido

import kotlinx.serialization.Serializable

@Serializable
data class GruposResumenDto(
    val cursoContenidoId: Int = 0,
    val maxEstudiantesPorGrupo: Int? = null,
    val grupos: List<GrupoContenidoDto> = emptyList(),
    val estudiantesSinGrupo: List<EstudianteSinGrupoDto> = emptyList()
)

@Serializable
data class GrupoContenidoDto(
    val id: Int,
    val cursoContenidoId: Int = 0,
    val nombre: String = "",
    val orden: Int = 0,
    val estado: Boolean = true,
    val estudiantes: List<GrupoEstudianteDto> = emptyList()
)

@Serializable
data class GrupoEstudianteDto(
    val id: Int = 0,
    val estudianteId: Int,
    val estudianteNombre: String = "",
    val estudianteDni: String = ""
)

@Serializable
data class EstudianteSinGrupoDto(
    val estudianteId: Int,
    val estudianteNombre: String = "",
    val estudianteDni: String = ""
)

@Serializable
data class CrearGrupoRequest(
    val cursoContenidoId: Int,
    val nombre: String
)

@Serializable
data class ActualizarGrupoRequest(
    val nombre: String
)

@Serializable
data class AsignarEstudiantesGrupoRequest(
    val estudianteIds: List<Int>
)

@Serializable
data class ConfigurarMaxEstudiantesRequest(
    val maxEstudiantesPorGrupo: Int?
)

@Serializable
data class CalificarGruposLoteRequest(
    val grupos: List<CalificarGrupoDto>
)

@Serializable
data class CalificarGrupoDto(
    val grupoId: Int,
    val nota: Double,
    val observacion: String? = null,
    val overrides: List<OverrideMiembroDto> = emptyList()
)

@Serializable
data class OverrideMiembroDto(
    val estudianteId: Int,
    val nota: Double,
    val observacion: String? = null
)
