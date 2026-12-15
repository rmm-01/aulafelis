package com.aulafelis.app.data.network.dto.profesorcurso

import kotlinx.serialization.Serializable

@Serializable
data class ProfesorCursoListaDto(
    val id: Int,
    val profesorId: Int,
    val profesorNombreCompleto: String? = null,
    val cursoId: Int,
    val cursoNombre: String? = null,
    val anio: Int = 0,
    val estado: Boolean = true,
    val rowVersion: String? = null
)

@Serializable
data class AsignarProfesorCursoBatchRequest(
    val profesorId: Int,
    val cursoIds: List<Int>,
    val anio: Int
)
