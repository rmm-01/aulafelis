package com.aulafelis.app.data.network.dto.asistencia

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class SalonDto(
    val salonId: Int,
    val grado: String,
    val gradoCodigo: String,
    val graOrden: Int? = null,
    val seccion: String,
    val nombreSalon: String,
    val anio: Int,
    val totalEstudiantes: Int
) {
    // Fallback por palabras clave cuando backend no retorna graOrden (case-insensitive)
    val ordenEfectivo: Int get() {
        if (graOrden != null && graOrden > 0) return graOrden
        return inferirOrden(grado)
    }

    val tieneBiometrico: Boolean get() = ordenEfectivo >= UMBRAL_BIOMETRICO

    companion object {
        // INV-C11: = `AsistenciaGrados.UmbralGradoAsistenciaDiaria` del backend (5 = 2do Primaria; era 8 hasta 2026-10).
        const val UMBRAL_BIOMETRICO = 5

        fun inferirOrden(nombre: String): Int {
            val n = nombre.lowercase()
            return when {
                "inicial" in n -> when {
                    "1ro" in n || "primero" in n -> 1
                    "2do" in n || "segundo" in n -> 2
                    "3ro" in n || "tercero" in n -> 3
                    else -> 0
                }
                "primaria" in n -> when {
                    "1ro" in n || "primero" in n -> 4
                    "2do" in n || "segundo" in n -> 5
                    "3ro" in n || "tercero" in n -> 6
                    "4to" in n || "cuarto" in n  -> 7
                    "5to" in n || "quinto" in n  -> 8
                    "6to" in n || "sexto" in n   -> 9
                    else -> 0
                }
                "secundaria" in n -> when {
                    "1ro" in n || "primero" in n -> 10
                    "2do" in n || "segundo" in n -> 11
                    "3ro" in n || "tercero" in n -> 12
                    "4to" in n || "cuarto" in n  -> 13
                    "5to" in n || "quinto" in n  -> 14
                    else -> 0
                }
                else -> 0
            }
        }
    }
}

@Serializable
data class ProfesorSedeDto(
    val profesorId: Int,
    @SerialName("dNI") @JsonNames("DNI", "dni") val dni: String?,
    val nombreCompleto: String,
    val salones: List<String>
)

@Serializable
data class AsistenciaProfesorDto(
    val profesorId: Int = 0,
    @SerialName("dNI") @JsonNames("DNI", "dni") val dni: String? = null,
    val nombreCompleto: String = "",
    val sede: String = "",
    val sedeId: Int = 0,
    val tipoPersona: String = "P",
    val asistencias: List<AsistenciaDetalleDto> = emptyList()
)

@Serializable
data class AsistenciaDiaProfesoresDto(
    val profesores: List<AsistenciaProfesorDto> = emptyList(),
    val estadisticas: EstadisticasSalonDto = EstadisticasSalonDto()
)

@Serializable
data class AsistenciaDetalleDto(
    val asistenciaId: Int = 0,
    val fecha: String,
    val horaEntrada: String? = null,
    val horaSalida: String? = null,
    val estado: String = "",
    val estadoCodigo: String = "",
    val estadoDescripcion: String = "",
    val estadoIngreso: String = "",
    val estadoSalida: String = "",
    val observacion: String? = null,
    val puedeJustificar: Boolean = false,
    val esJustificado: Boolean = false,
    val tipoPersona: String = "E"
)

@Serializable
data class EstudianteAsistenciaDto(
    val estudianteId: Int,
    @SerialName("dNI") @JsonNames("DNI", "dni") val dni: String?,
    val nombreCompleto: String,
    val grado: String,
    val seccion: String,
    val asistencias: List<AsistenciaDetalleDto>
)

@Serializable
data class EstadisticasDiaDto(
    val fecha: String = "",
    val totalEstudiantes: Int = 0,
    val conEntrada: Int = 0,
    val asistenciasCompletas: Int = 0,
    val faltas: Int = 0,
    val porcentajeAsistencia: Double = 0.0
)

@Serializable
data class EstadisticasSalonDto(
    val total: Int = 0,
    val asistio: Int = 0,
    val tardanza: Int = 0,
    val falta: Int = 0,
    val justificado: Int = 0,
    val pendiente: Int = 0
)

@Serializable
data class AsistenciaDiaDto(
    val estudiantes: List<EstudianteAsistenciaDto> = emptyList(),
    val estadisticas: EstadisticasSalonDto = EstadisticasSalonDto()
)

@Serializable
data class EstudianteDiaDto(
    @SerialName("dNI") @JsonNames("DNI", "dni") val dni: String?,
    val nombreCompleto: String,
    val estadoCodigo: String,
    val estadoDescripcion: String,
    val horaEntrada: String?
)

// ─── Asistente Administrativo ─────────────────────────────────────────────────

@Serializable
data class AsistenciaAsistenteAdminDto(
    val asistenteAdminId: Int = 0,
    @SerialName("dNI") @JsonNames("DNI", "dni") val dni: String?,
    val nombreCompleto: String,
    val sede: String = "",
    val sedeId: Int = 0,
    val tipoPersona: String = "A",
    val asistencias: List<AsistenciaDetalleDto> = emptyList()
)

@Serializable
data class AsistenciaDiaAsistentesAdminDto(
    val asistentesAdmin: List<AsistenciaAsistenteAdminDto> = emptyList(),
    val estadisticas: EstadisticasSalonDto = EstadisticasSalonDto()
)

@Serializable
data class AsistenciaDiaStaffDto(
    val staff: List<AsistenciaAsistenteAdminDto> = emptyList(),
    val estadisticas: EstadisticasSalonDto = EstadisticasSalonDto()
)

// ─── Estadísticas Multi-Rol ──────────────────────────────────────────────────

@Serializable
data class EstadisticasMultiRolDiaDto(
    val fecha: String = "",
    val roles: List<EstadisticasMultiRolDto> = emptyList(),
    val totalSalones: Int? = null,
    val salonesConRegistro: Int? = null
)

@Serializable
data class EstadisticasMultiRolDto(
    val total: Int = 0,
    val conEntrada: Int = 0,
    val completas: Int = 0,
    val faltas: Int = 0,
    val porcentaje: Double = 0.0,
    val tipoPersona: String = "",
    val tardanza: Int = 0
)
