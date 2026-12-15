package com.aulafelis.app.data.network.dto.usuarios

import kotlinx.serialization.Serializable

/** `GET api/view-as/sujetos` — profesores/estudiantes activos para "Ver como". */
@Serializable
data class ViewAsSujetoDto(
    val id: Long,
    val nombreCompleto: String,
    val rol: String,
    val dni: String? = null
)

@Serializable
data class ViewAsSujetosResultDto(
    val usuarios: List<ViewAsSujetoDto> = emptyList(),
    val total: Int = 0
)
