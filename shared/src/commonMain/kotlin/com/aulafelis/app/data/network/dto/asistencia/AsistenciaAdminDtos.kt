package com.aulafelis.app.data.network.dto.asistencia

import kotlinx.serialization.Serializable

@Serializable
data class AsistenciaAdminListaDto(
    val asistenciaId: Int,
    val estudianteId: Int,
    val dni: String,
    val nombreCompleto: String,
    val grado: String? = null,
    val seccion: String? = null,
    val sede: String? = null,
    val sedeId: Int = 0,
    val fecha: String,
    val horaEntrada: String? = null,
    val horaSalida: String? = null,
    val estado: String,
    val observacion: String? = null,
    val origenManual: Boolean = false,
    val editadoManualmente: Boolean = false,
    val estadoCodigo: String? = null,
    val rowVersion: String? = null,
    val tipoPersona: String = "E",
    val contextoPersona: String? = null
)

@Serializable
data class AsistenciaAdminEstadisticasDto(
    val fecha: String,
    val totalRegistros: Int = 0,
    val completas: Int = 0,
    val incompletas: Int = 0,
    val registrosManuales: Int = 0,
    val registrosWebhook: Int = 0,
    val totalEstudiantes: Int = 0,
    val totalProfesores: Int = 0,
    val completasEstudiantes: Int = 0,
    val completasProfesores: Int = 0,
    val totalAsistentesAdmin: Int = 0,
    val completasAsistentesAdmin: Int = 0,
    val asistio: Int = 0,
    val falta: Int = 0,
    val tardanza: Int = 0,
    val total: Int = 0,
    val porcentajeAsistencia: Double = 0.0
)

@Serializable
data class PersonaParaSeleccionDto(
    val estudianteId: Int,
    val dni: String,
    val nombreCompleto: String,
    val grado: String? = null,
    val seccion: String? = null,
    val sedeId: Int? = null,
    val sede: String? = null,
    val tipoPersona: String = "E",
    val contextoPersona: String? = null
)

// Requests

@Serializable
data class CrearEntradaManualRequest(
    val estudianteId: Int,
    val sedeId: Int,
    val horaEntrada: String,
    val observacion: String? = null,
    val tipoPersona: String = "E"
)

@Serializable
data class CrearSalidaManualRequest(
    val asistenciaId: Int,
    val horaSalida: String,
    val observacion: String? = null,
    val tipoPersona: String = "E"
)

@Serializable
data class CrearAsistenciaCompletaRequest(
    val estudianteId: Int,
    val sedeId: Int,
    val horaEntrada: String,
    val horaSalida: String,
    val observacion: String? = null,
    val tipoPersona: String = "E"
)

@Serializable
data class ActualizarHorasRequest(
    val horaEntrada: String? = null,
    val horaSalida: String? = null,
    val limpiarEntrada: Boolean = false,
    val limpiarSalida: Boolean = false,
    val observacion: String? = null,
    val rowVersion: String,
    val tipoPersona: String = "E"
)

@Serializable
data class EnviarCorreosAsistenciaRequest(
    val asistenciaIds: List<Int>
)

@Serializable
data class EnviarCorreosResultadoDto(
    val total: Int = 0,
    val encolados: Int = 0,
    val sinCorreo: Int = 0,
    val noEncontrados: Int = 0
)

@Serializable
data class EstadoAsistenciaDto(
    val codigo: String,
    val descripcion: String
)

@Serializable
data class CrossChexSyncStatusDto(
    val jobId: String = "",
    val estado: String = "",
    val pagina: Int? = null,
    val totalPaginas: Int? = null,
    val fase: String? = null,
    val diaActual: Int? = null,
    val totalDias: Int? = null,
    val fechaInicio: String? = null,
    val fechaFin: String? = null,
    val mensaje: String? = null,
    val iniciadoEn: String = "",
    val finalizadoEn: String? = null,
    val error: String? = null,
    val delayEntrePasosSegundos: Int = 0
)
