package com.aulafelis.app.data.network.dto.auth

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    @SerialName("DNI") val dni: String,
    @SerialName("Contraseña") val contrasena: String,
    @SerialName("Rol") val rol: String,
    @SerialName("RememberMe") val rememberMe: Boolean = false
)
