package com.aulafelis.app.data.network.dto.configuracion

import kotlinx.serialization.Serializable

@Serializable
data class PeriodoAcademicoDto(
    val id: Int,
    val nombre: String,
    val nivel: String,
    val anio: Int,
    val orden: Int,
    val fechaInicio: String? = null,
    val fechaFin: String? = null,
    val estadoCierre: String = "ABIERTO",
    val fechaCierre: String? = null,
    val usuarioCierre: String? = null
)

@Serializable
data class CrearPeriodoRequest(
    val nombre: String,
    val nivel: String,
    val anio: Int,
    val orden: Int,
    val fechaInicio: String? = null,
    val fechaFin: String? = null
)

@Serializable
data class CerrarPeriodoResultDto(
    val salonesCreados: Int = 0,
    val estudiantesPendientes: Int = 0,
    val mensaje: String = ""
)
