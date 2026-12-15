package com.aulafelis.app.data.network.dto.auth

import kotlinx.serialization.Serializable

@Serializable
data class LoginResponseDto(
    val success: Boolean,
    val token: String,
    val refreshToken: String? = null,
    val rol: String,
    val nombreCompleto: String,
    val entityId: Int,
    val sedeId: Int,
    val mensaje: String = ""
)
