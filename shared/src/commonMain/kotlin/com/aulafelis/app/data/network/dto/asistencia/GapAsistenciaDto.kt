package com.aulafelis.app.data.network.dto.asistencia

import kotlinx.serialization.Serializable

@Serializable
data class AsistenciaSinCorreoDto(
    val alumno: String = "",
    val grado: String = "",
    val tipo: String = "",
    val horaRegistro: String = "",
    val outboxId: Long? = null,
    val outboxEstado: String? = null,
    val estudianteId: Int = 0,
    val salonId: Int = 0,
    val salonNombre: String = ""
)

@Serializable
data class EmailOutboxListaDto(
    val id: Long = 0,
    val tipo: String = "",
    val estado: String = "",
    val destinatario: String = "",
    val asunto: String = "",
    val entidadOrigen: String? = null,
    val entidadId: Int? = null,
    val intentos: Int = 0,
    val maxIntentos: Int = 0,
    val ultimoError: String? = null,
    val ultimoErrorTransiente: String? = null,
    val tipoFallo: String? = null,
    val fechaEnvio: String? = null,
    val duracionMs: Int? = null,
    val usuarioReg: String = "",
    val fechaReg: String = "",
    val correlationId: String? = null
)
