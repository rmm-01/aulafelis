package com.aulafelis.app.data.network.dto.auth

import kotlinx.serialization.Serializable

@Serializable
data class SolicitarOtpRequest(
    val dni: String,
    val rol: String
)

@Serializable
data class SolicitarOtpResponse(
    val success: Boolean = false,
    val mensaje: String = "",
    val emailEnmascarado: String? = null
)

@Serializable
data class VerificarOtpRequest(
    val dni: String,
    val rol: String,
    val otp: String
)

@Serializable
data class VerificarOtpResponse(
    val success: Boolean = false,
    val mensaje: String = "",
    val resetToken: String? = null
)

@Serializable
data class ResetearContrasenaRequest(
    val resetToken: String,
    val nuevaContrasena: String
)

@Serializable
data class ResetearContrasenaResponse(
    val success: Boolean = false,
    val mensaje: String = ""
)
