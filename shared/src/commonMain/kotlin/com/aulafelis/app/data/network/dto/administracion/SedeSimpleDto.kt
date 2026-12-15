package com.aulafelis.app.data.network.dto.administracion

import kotlinx.serialization.Serializable

@Serializable
data class SedeSimpleDto(
    val id: Int,
    val nombre: String
)
