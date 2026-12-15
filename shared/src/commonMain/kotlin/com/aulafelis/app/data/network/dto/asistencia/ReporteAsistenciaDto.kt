package com.aulafelis.app.data.network.dto.asistencia

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class ReporteFiltradoAsistenciaDto(
    val nombreSede: String = "",
    val filtroEstado: String = "",
    val filtroEstadoDescripcion: String = "",
    val rangoTipo: String = "",
    val fechaInicio: String = "",
    val fechaFin: String = "",
    val totalSalones: Int = 0,
    val totalEstudiantesGeneral: Int = 0,
    val totalFiltrados: Int = 0,
    val salones: List<SalonReporteFiltradoDto> = emptyList(),
    val estadisticas: EstadisticasReporteDto = EstadisticasReporteDto(),
    val tipoPersona: String = "E",
    val diasFeriados: List<Int>? = null,
    val profesores: List<PersonaReporteDto>? = null,
    val totalProfesoresGeneral: Int = 0,
    val totalProfesoresFiltrados: Int = 0,
    val asistentesAdmin: List<PersonaReporteDto>? = null,
    val totalAsistentesAdminGeneral: Int = 0,
    val totalAsistentesAdminFiltrados: Int = 0,
    val coordinadores: List<PersonaReporteDto>? = null,
    val totalCoordinadoresGeneral: Int = 0,
    val totalCoordinadoresFiltrados: Int = 0,
    val promotores: List<PersonaReporteDto>? = null,
    val totalPromotoresGeneral: Int = 0,
    val totalPromotoresFiltrados: Int = 0
)

@Serializable
data class SalonReporteFiltradoDto(
    val grado: String = "",
    val seccion: String = "",
    val totalEstudiantes: Int = 0,
    val totalFiltrados: Int = 0,
    val estudiantes: List<PersonaReporteDto> = emptyList(),
    val estadisticas: EstadisticasReporteDto = EstadisticasReporteDto(),
    val porcentajeAsistencia: Double = 0.0,
    val diasEnMes: Int? = null,
    val nombreMes: String? = null
)

@Serializable
data class PersonaReporteDto(
    @SerialName("dNI") @JsonNames("DNI", "dni") val dni: String? = null,
    val nombreCompleto: String = "",
    val cantidadDias: Int = 0,
    val horaLlegada: String? = null,
    val horaSalida: String? = null,
    val observacion: String? = null,
    val estadoCodigo: String = "-",
    val estadoDescripcion: String = "",
    val asistenciasDiarias: List<AsistenciaDiaMatrizDto>? = null,
    val totalAsistencias: Int? = null,
    val totalFaltas: Int? = null,
    val totalTardanzas: Int? = null,
    val totalJustificados: Int? = null
)

@Serializable
data class AsistenciaDiaMatrizDto(
    val dia: Int,
    val estadoCodigo: String = "-",
    val esFeriado: Boolean = false
)

@Serializable
data class EstadisticasReporteDto(
    val total: Int = 0,
    val asistio: Int = 0,
    val tardanza: Int = 0,
    val falta: Int = 0,
    val justificado: Int = 0,
    val pendiente: Int = 0
)

/** `GET api/BimestresAsistencia?anio=` — fechas como hora de pared sin offset. */
@Serializable
data class BimestreAsistenciaDto(
    val id: Int,
    val anio: Int,
    val numero: Int,
    val nombre: String,
    val fechaInicio: String,
    val fechaFin: String,
    val rowVersion: String? = null
)
