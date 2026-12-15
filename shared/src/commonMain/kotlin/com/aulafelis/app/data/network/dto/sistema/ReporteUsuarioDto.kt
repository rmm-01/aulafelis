package com.aulafelis.app.data.network.dto.sistema

import kotlinx.serialization.Serializable

@Serializable
data class CrearReporteUsuarioRequest(
    val tipo: String,
    val descripcion: String,
    val propuesta: String? = null,
    val url: String = "android://aulafeliskotlin",
    val plataforma: String = "ANDROID"
)

@Serializable
data class ReporteUsuarioResponseDto(
    val id: Int,
    val mensaje: String? = null
)
