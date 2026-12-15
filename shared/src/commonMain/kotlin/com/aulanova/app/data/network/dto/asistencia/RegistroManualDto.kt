package com.aulanova.app.data.network.dto.asistencia

import kotlinx.serialization.Serializable

@Serializable
data class RegistroManualDto(
    val dni: String,
    val ubicacion: String = "",
    val fecha: String
)
