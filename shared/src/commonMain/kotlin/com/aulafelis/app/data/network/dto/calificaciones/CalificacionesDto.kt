package com.aulafelis.app.data.network.dto.calificaciones

import com.aulafelis.app.data.network.dto.configuracion.ConfiguracionCalificacionListDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

// ─── Evaluación con notas (vista Profesor) ────────────────────────────────────

@Serializable
data class CalificacionConNotasDto(
    val id: Int,
    val cursoContenidoId: Int,
    val tareaId: Int? = null,
    val semanaId: Int,
    val numeroSemana: Int,
    val titulo: String,
    val peso: Double,
    val fechaEvaluacion: String,
    val tipo: String,
    val esGrupal: Boolean = false,
    val estado: Boolean = true,
    val notas: List<CalificacionNotaDto> = emptyList()
)

@Serializable
data class CalificacionNotaDto(
    val id: Int,
    val calificacionId: Int,
    val estudianteId: Int,
    val estudianteNombre: String,
    val estudianteDni: String? = null,
    val nota: Double,
    val observacion: String? = null,
    val fechaCalificacion: String,
    val esEditable: Boolean = false,
    val grupoId: Int? = null,
    val grupoNombre: String? = null
)

// ─── Períodos ─────────────────────────────────────────────────────────────────

@Serializable
data class PeriodoCalificacionDto(
    val id: Int,
    val nombre: String,
    val orden: Int,
    val semanaInicio: Int,
    val semanaFin: Int
)

// ─── Vista Estudiante: mis-notas ──────────────────────────────────────────────

@Serializable
data class EstudianteMisNotasDto(
    val cursoContenidoId: Int,
    val cursoNombre: String,
    val salonDescripcion: String,
    val evaluaciones: List<CalificacionConMiNotaDto> = emptyList(),
    val periodos: List<PeriodoCalificacionDto> = emptyList(),
    val promedios: PromediosDto = PromediosDto(),
    val cursoId: Int? = null,
    // INV-U06: escala del salón del curso (vigesimal o literal), resuelta por el backend.
    val escalaCalificacion: ConfiguracionCalificacionListDto? = null
)

@Serializable
data class CalificacionConMiNotaDto(
    val id: Int,
    val cursoContenidoId: Int,
    val tareaId: Int? = null,
    val semanaId: Int,
    val numeroSemana: Int,
    val titulo: String,
    val peso: Double,
    val fechaEvaluacion: String,
    val tipo: String,
    val esGrupal: Boolean = false,
    val estado: Boolean = true,
    val nota: Double? = null,
    val observacion: String? = null,
    val promedioGeneral: Double? = null,
    // INV-C12: sin nota y con el plazo vencido, cuenta como 0.
    val vencida: Boolean = false
)

@Serializable
data class PromediosDto(
    val porSemana: List<PromedioSemanaDto> = emptyList(),
    val porPeriodo: List<PromedioPeriodoDto> = emptyList(),
    val general: Double? = null,
    // INV-C12: promedio sobre lo ya calificado y qué % del peso total cubre. Null en
    // `coberturaEvaluada` = backend sin el campo; se cae a `general`.
    val promedioParcial: Double? = null,
    val coberturaEvaluada: Int? = null
)

@Serializable
data class PromedioSemanaDto(
    val numeroSemana: Int,
    val promedio: Double? = null
)

@Serializable
data class PromedioPeriodoDto(
    val periodoNombre: String,
    val promedio: Double? = null,
    val promedioParcial: Double? = null,
    val coberturaEvaluada: Int? = null
)

// ─── Vista Salón (Profesor/Admin) ─────────────────────────────────────────────

@Serializable
data class SalonNotasResumenDto(
    val salonId: Int,
    val cursoNombre: String,
    val evaluaciones: List<CalificacionConNotasDto> = emptyList(),
    val periodos: List<PeriodoCalificacionDto> = emptyList(),
    val estudiantes: List<EstudianteNotasResumenDto> = emptyList()
)

@Serializable
data class EstudianteNotasResumenDto(
    val estudianteId: Int,
    @SerialName("dNI") @JsonNames("DNI", "dni") val dni: String? = null,
    val nombreCompleto: String,
    val notas: List<NotaResumenDto> = emptyList(),
    val promedios: List<PromedioResumenDto> = emptyList()
)

@Serializable
data class NotaResumenDto(
    val calificacionId: Int,
    val nota: Double? = null
)

@Serializable
data class PromedioResumenDto(
    val periodo: String,
    val promedio: Double? = null
)

// ─── Request bodies ───────────────────────────────────────────────────────────

@Serializable
data class CalificarLoteDto(
    val notas: List<NotaEntradaDto>
)

@Serializable
data class NotaEntradaDto(
    val estudianteId: Int,
    val nota: Double,
    val observacion: String? = null
)

@Serializable
data class ActualizarNotaDto(
    val nota: Double,
    val observacion: String? = null
)

@Serializable
data class CrearCalificacionDto(
    val cursoContenidoId: Int,
    val tareaId: Int? = null,
    val semanaId: Int,
    val titulo: String,
    val peso: Double,
    val fechaEvaluacion: String,
    val tipo: String,
    val esGrupal: Boolean = false
)

@Serializable
data class CambiarTipoCalificacionDto(
    val esGrupal: Boolean
)

@Serializable
data class CrearPeriodoDto(
    val cursoContenidoId: Int,
    val nombre: String,
    val orden: Int,
    val semanaInicio: Int,
    val semanaFin: Int
)

/** INV: la suma de pesos de un contenido no pasa de 1 (100 %). */
@Serializable
data class CupoPesoDto(
    val pesoUsado: Double,
    val cupoRestante: Double
)

@Serializable
data class ImpactoCambioTipoDto(
    val esGrupalDestino: Boolean,
    val notasConservadas: Int = 0,
    val notasQuePasanAExcepcion: Int = 0,
    val notasSinGrupo: Int = 0,
    val gruposQueDejanDeExistir: Int = 0,
    val tieneTareaEnlazada: Boolean = false,
    val entregasPublicadasQueCambianDeVisibilidad: Int = 0
)

/** Valores que acepta `ValidarTipoEvaluacion` del backend (sin tilde: es el contrato). */
object TipoEvaluacion {
    val TODOS = listOf("Tarea", "Examen", "Exposicion", "Participacion", "Otro")
    fun etiqueta(tipo: String): String = when (tipo) {
        "Exposicion" -> "Exposición"
        "Participacion" -> "Participación"
        else -> tipo
    }
}
