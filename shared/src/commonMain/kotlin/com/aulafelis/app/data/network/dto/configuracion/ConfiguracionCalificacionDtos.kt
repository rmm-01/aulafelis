package com.aulafelis.app.data.network.dto.configuracion

import kotlinx.serialization.Serializable

@Serializable
data class ConfiguracionCalificacionListDto(
    val id: Int,
    val nivel: String,
    val tipoCalificacion: String,
    val notaMinAprobatoria: Double? = null,
    val anio: Int,
    val estado: Boolean = true,
    val literales: List<ConfiguracionLiteralDto> = emptyList()
)

@Serializable
data class ConfiguracionLiteralDto(
    val id: Int = 0,
    val letra: String,
    val descripcion: String,
    val notaMinima: Double? = null,
    val notaMaxima: Double? = null,
    val orden: Int,
    val esAprobatoria: Boolean = false
)

@Serializable
data class CrearConfiguracionCalificacionRequest(
    val nivel: String,
    val tipoCalificacion: String,
    val notaMinAprobatoria: Double? = null,
    val anio: Int,
    val literales: List<CrearConfiguracionLiteralRequest> = emptyList()
)

@Serializable
data class ActualizarConfiguracionCalificacionRequest(
    val tipoCalificacion: String,
    val notaMinAprobatoria: Double? = null,
    val literales: List<CrearConfiguracionLiteralRequest> = emptyList()
)

@Serializable
data class CrearConfiguracionLiteralRequest(
    val letra: String,
    val descripcion: String,
    val notaMinima: Double? = null,
    val notaMaxima: Double? = null,
    val orden: Int,
    val esAprobatoria: Boolean = false
)
