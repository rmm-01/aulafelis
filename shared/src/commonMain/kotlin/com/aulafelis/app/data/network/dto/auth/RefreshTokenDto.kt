package com.aulafelis.app.data.network.dto.auth

import kotlinx.serialization.Serializable

@Serializable
data class RefreshRequest(
    val refreshToken: String
)

@Serializable
data class RefreshResponseDto(
    val token: String,
    val refreshToken: String? = null
)
