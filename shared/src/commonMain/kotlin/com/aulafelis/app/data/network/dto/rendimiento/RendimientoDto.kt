package com.aulafelis.app.data.network.dto.rendimiento

import kotlinx.serialization.Serializable

@Serializable
data class ReporteRendimientoPropioDto(
    val cursos: List<RendimientoPropioCursoDto> = emptyList()
)

@Serializable
data class RendimientoPropioCursoDto(
    val cursoContenidoId: Int,
    val cursoNombre: String,
    val anio: Int,
    val periodos: List<RendimientoPeriodoEstudianteDto> = emptyList()
)

@Serializable
data class RendimientoPeriodoEstudianteDto(
    val periodoId: Int,
    val periodoNombre: String,
    val periodoOrden: Int,
    val promedio: Double? = null,
    val outlierVsPeriodoAnterior: Double? = null,
    val outlierVsAnioAnterior: Double? = null
)

// ─── Agregado por curso-contenido (institucional y detalle) ──────────────────

@Serializable
data class ReporteRendimientoDto(
    val cursoContenidoId: Int,
    val cursoNombre: String,
    val salonDescripcion: String,
    val periodos: List<RendimientoPeriodoDto> = emptyList()
)

@Serializable
data class RendimientoPeriodoDto(
    val periodoId: Int,
    val periodoNombre: String,
    val periodoOrden: Int,
    val promedioCurso: Double? = null,
    val totalEstudiantesConNota: Int = 0,
    val outlierVsPeriodoAnterior: Double? = null,
    val outlierVsAnioAnterior: Double? = null
)

// ─── Desglose por estudiante de un curso-contenido ────────────────────────────

@Serializable
data class ReporteRendimientoEstudiantesDto(
    val cursoContenidoId: Int,
    val cursoNombre: String,
    val salonDescripcion: String,
    val estudiantes: List<RendimientoEstudianteDto> = emptyList()
)

@Serializable
data class RendimientoEstudianteDto(
    val estudianteId: Int,
    val estudianteNombre: String,
    val periodos: List<RendimientoPeriodoEstudianteDto> = emptyList()
)
