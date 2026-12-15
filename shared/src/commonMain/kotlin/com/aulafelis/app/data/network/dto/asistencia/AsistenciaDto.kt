package com.aulafelis.app.data.network.dto.asistencia

import kotlinx.serialization.Serializable


@Serializable
data class ConteoEstadosDto(
    val asistio: Int = 0,
    val tardanza: Int = 0,
    val falta: Int = 0,
    val justificado: Int = 0,
    val pendiente: Int = 0
)

@Serializable
data class ConteoEstadosMensualDto(
    val ingresos: ConteoEstadosDto = ConteoEstadosDto(),
    val salidas: ConteoEstadosDto = ConteoEstadosDto()
)

// Respuesta real del endpoint mis-asistencias
@Serializable
data class ResumenAsistenciaDto(
    val totalDias: Int = 0,
    val diasAsistidos: Int = 0,
    val faltas: Int = 0,
    val tardanzas: Int = 0,
    val porcentajeAsistencia: Double = 0.0,
    val detalle: List<AsistenciaDetalleDto> = emptyList(),
    val conteoEstados: ConteoEstadosMensualDto = ConteoEstadosMensualDto(),
    val graOrden: Int? = null
)

// Mantener para apoderado
@Serializable
data class HijoApoderadoDto(
    val estudianteId: Int,
    val nombreCompleto: String,
    val grado: String,
    val seccion: String
)

// ─── DTOs que siguen siendo usados por director/profesor ─────────────────────

@Serializable
data class AsistenciaDiariaDto(
    val fecha: String,
    val estado: String,
    val horaEntrada: String?,
    val horaSalida: String? = null,
    val justificacion: String?
)

@Serializable
data class ConsultaAsistenciaResponse(
    val registros: List<AsistenciaDiariaDto> = emptyList(),
    val totalDias: Int = 0,
    val asistencias: Int = 0,
    val tardanzas: Int = 0,
    val faltas: Int = 0
)
