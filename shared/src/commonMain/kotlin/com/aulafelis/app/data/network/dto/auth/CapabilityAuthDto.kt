package com.aulafelis.app.data.network.dto.auth

import kotlinx.serialization.Serializable

@Serializable
data class CapabilityAuthDto(
    val codigo: String,
    val ruta: String? = null
)
