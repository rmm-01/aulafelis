package com.aulafelis.app.data.network.dto.videoconferencia

import kotlinx.serialization.Serializable

@Serializable
data class VideoTokenDto(
    val jwt: String,
    val appId: String
)

@Serializable
data class SolicitarExcepcionVideoconferenciaRequest(
    val roomName: String,
    val motivo: String
)

@Serializable
data class SetHabilitacionSalaRequest(
    val habilitada: Boolean,
    // Hora de pared de Perú sin offset (`yyyy-MM-ddTHH:mm`); van juntos o ninguno.
    val desde: String? = null,
    val hasta: String? = null,
    // Obligatorio al abrir fuera del horario de clase o al fijar un intervalo.
    val motivo: String? = null
)
