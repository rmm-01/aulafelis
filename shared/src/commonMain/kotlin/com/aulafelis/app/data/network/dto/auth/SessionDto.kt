package com.aulafelis.app.data.network.dto.auth

import kotlinx.serialization.Serializable

@Serializable
data class StoredSessionDto(
    val sessionId: String,
    val nombreCompleto: String,
    val rol: String,
    val entityId: Int,
    val sedeId: Int
)
