package com.aulafelis.app.data.network.dto.auth

import kotlinx.serialization.Serializable

@Serializable
data class CambiarContrasenaRequest(
    val contrasenaActual: String,
    val nuevaContrasena: String
)
