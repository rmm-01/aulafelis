package com.aulafelis.app.data.network.dto.asistencia

import kotlinx.serialization.Serializable

@Serializable
data class TendenciaAsistenciaDto(
    val nombreSede: String = "",
    val rango: String = "",
    val fechaInicio: String = "",
    val fechaFin: String = "",
    val puntos: List<PuntoTendenciaAsistenciaDto> = emptyList()
)

@Serializable
data class PuntoTendenciaAsistenciaDto(
    val fecha: String = "",
    val fechaFin: String? = null,
    val porcentajesPorTipo: Map<String, Double> = emptyMap()
)
