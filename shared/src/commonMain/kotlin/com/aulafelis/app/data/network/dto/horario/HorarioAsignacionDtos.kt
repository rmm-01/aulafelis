package com.aulafelis.app.data.network.dto.horario

import kotlinx.serialization.Serializable

@Serializable
data class AsignarProfesorRequest(
    val horarioId: Int,
    val profesorId: Int,
    val usuarioMod: String = "admin"
)

@Serializable
data class AsignarEstudiantesRequest(
    val horarioId: Int,
    val estudianteIds: List<Int>? = null,
    val usuarioReg: String = "admin"
)
