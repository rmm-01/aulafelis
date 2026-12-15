package com.aulafelis.app.data.network.dto.permisos

import kotlinx.serialization.Serializable

@Serializable
data class ValidarFechasJustificacionDto(
    val estudianteId: Int,
    val fechas: List<String>
)

@Serializable
data class ValidarFechasResultadoDto(
    val fechas: List<FechaValidacion> = emptyList()
)

@Serializable
data class FechaValidacion(
    val fecha: String,
    val valida: Boolean,
    val razon: String? = null
)
