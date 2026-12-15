package com.aulafelis.app.data.network.dto.mensajeria

import kotlinx.serialization.Serializable

@Serializable
data class ConversacionListDto(
    val id: Int,
    val asunto: String,
    val creadorDni: String,
    val creadorNombre: String,
    val fechaCreacion: String,
    val ultimoMensajeFecha: String? = null,
    val ultimoMensajePreview: String? = null,
    val totalParticipantes: Int = 0,
    val mensajesNoLeidos: Int = 0,
    val esGrupal: Boolean = false
)

@Serializable
data class ConversacionDetalleDto(
    val id: Int,
    val asunto: String,
    val creadorDni: String,
    val fechaCreacion: String,
    val participantes: List<ParticipanteDto> = emptyList(),
    val mensajes: List<MensajeDto> = emptyList()
)

@Serializable
data class ParticipanteDto(
    val dni: String,
    val nombre: String,
    val rol: String,
    val ultimaLectura: String? = null
)

@Serializable
data class MensajeDto(
    val id: Int,
    val remitenteDni: String,
    val remitenteNombre: String,
    val contenido: String,
    val fechaEnvio: String,
    val esMio: Boolean = false
)

@Serializable
data class DestinatarioDto(
    val dni: String,
    val nombre: String,
    val detalle: String? = null
)

@Serializable
data class DestinatariosDisponiblesDto(
    val profesores: List<DestinatarioDto> = emptyList(),
    val estudiantes: List<DestinatarioDto> = emptyList(),
    val companeros: List<DestinatarioDto> = emptyList(),
    val puedeEnviarATodos: Boolean = false
)

@Serializable
data class CrearConversacionDto(
    val asunto: String,
    val destinariosDni: List<String>,
    // Opcional solo con `horarioId` (foro de salón): una conversación directa sin mensaje la
    // rechaza el backend con CONVERSACION_MENSAJE_INICIAL_REQUIRED.
    val mensajeInicial: String? = null,
    val horarioId: Int? = null
)

@Serializable
data class EnviarMensajeDto(
    val conversacionId: Int,
    val contenido: String
)
