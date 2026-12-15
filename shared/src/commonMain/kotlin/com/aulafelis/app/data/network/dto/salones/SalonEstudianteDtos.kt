package com.aulafelis.app.data.network.dto.salones

import kotlinx.serialization.Serializable

@Serializable
data class SalonEstudianteListDto(
    val estudianteId: Int,
    val dni: String,
    val nombreCompleto: String,
    val estadoMatricula: String
)

@Serializable
data class EstudianteDisponibleDto(
    val estudianteId: Int,
    val dni: String,
    val nombreCompleto: String
)

@Serializable
data class TransferirEstudianteRequest(
    val salonDestinoId: Int,
    val confirmar: Boolean = false
)

@Serializable
data class RetirarEstudianteRequest(
    val motivo: String,
    val confirmar: Boolean = false
)

@Serializable
data class AccionEstudianteSalonResponse(
    val ejecutado: Boolean,
    val requiereConfirmacion: Boolean,
    val advertencias: List<String> = emptyList()
)
