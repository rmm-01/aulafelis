package com.aulafelis.app.data.network.dto.asistencia

import kotlinx.serialization.Serializable

@Serializable
data class CierreMensualListaDto(
    val cierreId: Int,
    val sedeId: Int,
    val sede: String,
    val anio: Int,
    val mes: Int,
    val fechaCierre: String,
    val usuarioCierre: String,
    val observacion: String? = null,
    val activo: Boolean,
    val rowVersion: String? = null
)

@Serializable
data class CrearCierreMensualDto(
    val sedeId: Int,
    val anio: Int,
    val mes: Int,
    val observacion: String? = null
)

@Serializable
data class RevertirCierreMensualDto(
    val observacion: String,
    val rowVersion: String? = null
)
