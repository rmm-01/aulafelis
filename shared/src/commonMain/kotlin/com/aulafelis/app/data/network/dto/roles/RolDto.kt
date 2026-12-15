package com.aulafelis.app.data.network.dto.roles

import kotlinx.serialization.Serializable

@Serializable
data class RolDto(
    val id: Int,
    val codigo: String,
    val nombre: String,
    val esStaff: Boolean,
    val esPasivo: Boolean,
    val requiereSalon: Boolean,
    val orden: Int
)
