package com.aulafelis.app.data.network.dto.asistencia

import kotlinx.serialization.Serializable

@Serializable
data class JustificarAsistenciaRequest(
    val estudianteId: Int,
    val fecha: String,
    val observacion: String,
    val quitar: Boolean = false
)
