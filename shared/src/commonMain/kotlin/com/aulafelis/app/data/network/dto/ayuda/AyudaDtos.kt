package com.aulafelis.app.data.network.dto.ayuda

import kotlinx.serialization.Serializable

// ─── FAQ (usuario) ─────────────────────────────────────────────────────────────

@Serializable
data class FaqDto(
    val id: Int,
    val pregunta: String,
    val respuesta: String,
    val categoria: String? = null,
    val wizard: FaqWizardDto? = null
)

@Serializable
data class FaqWizardDto(
    val titulo: String? = null,
    val pasos: List<FaqPasoDto> = emptyList()
)

@Serializable
data class FaqPasoDto(
    val orden: Int,
    val texto: String,
    val imagenUrl: String? = null
)

// ─── Tickets (usuario) ──────────────────────────────────────────────────────────

@Serializable
data class TicketTipoDto(
    val id: Int,
    val nombre: String
)

@Serializable
data class CrearTicketDto(
    val tipoId: Int,
    val descripcion: String,
    val propuesta: String? = null
)

@Serializable
data class TicketDto(
    val id: Int,
    val tipoNombre: String,
    val descripcion: String,
    val propuesta: String? = null,
    val estado: String,
    val fechaReg: String,
    val fechaMod: String? = null
)

// ─── Salud de sede (usuario) ─────────────────────────────────────────────────────

@Serializable
data class CrearReporteSaludDto(
    val dimension: String,
    val rating: String
)

@Serializable
data class EstadoSaludSedeDto(
    val dimension: String,
    val rating: String,
    val fechaCalculo: String
)

// ─── FAQ (admin) ────────────────────────────────────────────────────────────────

@Serializable
data class FaqAdminDto(
    val id: Int,
    val pregunta: String,
    val respuesta: String,
    val categoria: String? = null,
    val capabilityId: Int? = null,
    val capabilityCodigo: String? = null,
    val estado: Boolean = true,
    val wizard: FaqWizardDto? = null,
    val rowVersion: String
)

@Serializable
data class WizardPasoInputDto(
    val orden: Int,
    val texto: String,
    val imagenUrl: String? = null
)

@Serializable
data class WizardInputDto(
    val titulo: String? = null,
    val pasos: List<WizardPasoInputDto> = emptyList()
)

@Serializable
data class CrearFaqDto(
    val pregunta: String,
    val respuesta: String,
    val categoria: String? = null,
    val capabilityId: Int? = null,
    val wizard: WizardInputDto? = null
)

@Serializable
data class ActualizarFaqDto(
    val pregunta: String,
    val respuesta: String,
    val categoria: String? = null,
    val capabilityId: Int? = null,
    val wizard: WizardInputDto? = null,
    val rowVersion: String
)

// ─── Tickets (admin) ────────────────────────────────────────────────────────────

@Serializable
data class TicketAdminDto(
    val id: Int,
    val tipoNombre: String,
    val descripcion: String,
    val propuesta: String? = null,
    val estado: String,
    val usuarioNombre: String,
    val fechaReg: String,
    val fechaMod: String? = null,
    val rowVersion: String
)

@Serializable
data class ActualizarEstadoTicketDto(
    val estado: String,
    val rowVersion: String
)

// ─── Tipos de ticket (admin) ─────────────────────────────────────────────────────

@Serializable
data class TicketTipoAdminDto(
    val id: Int,
    val nombre: String,
    val estado: Boolean = true,
    val rowVersion: String
)

@Serializable
data class CrearTicketTipoDto(
    val nombre: String
)

@Serializable
data class ActualizarTicketTipoDto(
    val nombre: String,
    val rowVersion: String
)

@Serializable
data class CambiarEstadoTicketTipoDto(
    val estado: Boolean,
    val rowVersion: String
)

// ─── Constantes espejo del backend ───────────────────────────────────────────────

object SaludSedeDimension {
    const val INFRAESTRUCTURA = "Infraestructura"
    const val PROFESORADO = "Profesorado"
    const val SITUACION_GENERAL = "SituacionGeneral"
    val TODAS = listOf(INFRAESTRUCTURA, PROFESORADO, SITUACION_GENERAL)
}

object SaludSedeRating {
    const val BIEN = "Bien"
    const val ADVERTENCIA = "Advertencia"
    const val CRITICO = "Critico"
    val TODOS = listOf(BIEN, ADVERTENCIA, CRITICO)
}

object TicketEstados {
    const val PENDIENTE = "PENDIENTE"
    const val EN_REVISION = "EN_REVISION"
    const val RESUELTO = "RESUELTO"
    val TODOS = listOf(PENDIENTE, EN_REVISION, RESUELTO)
}
