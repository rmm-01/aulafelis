package com.aulafelis.app.data.network.dto.configuracion

import kotlinx.serialization.Serializable

@Serializable
data class VersionMovilDto(
    val versionMinima: String = "1.0",
    val versionActual: String = "1.0",
    val forzarActualizacion: Boolean = false,
    val mensaje: String? = "Por favor actualiza la aplicación.",
    val urlTienda: String? = null
)
