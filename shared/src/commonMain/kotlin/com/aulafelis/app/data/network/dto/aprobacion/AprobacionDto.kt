package com.aulafelis.app.data.network.dto.aprobacion

import kotlinx.serialization.Serializable

@Serializable
data class SalonAprobacionListDto(
    val id: Int,
    val grado: String = "",
    val gradoOrden: Int = 0,
    val seccion: String = "",
    val sede: String = "",
    val anio: Int = 0,
    val estado: Boolean = true,
    val tutorNombre: String? = null,
    val totalEstudiantes: Int = 0,
    val aprobados: Int = 0,
    val desaprobados: Int = 0,
    val pendientes: Int = 0,
    val estadoPeriodo: String = "Abierto"
)

@Serializable
data class AprobacionEstudianteListDto(
    val id: Int = 0,
    val estudianteId: Int,
    val estudianteDni: String = "",
    val estudianteNombre: String = "",
    val salonId: Int = 0,
    val salonDescripcion: String = "",
    val periodoId: Int = 0,
    val estado: String = "",
    val esVacacional: Boolean = false,
    val salonDestinoId: Int? = null,
    val salonDestinoDescripcion: String? = null,
    val promedioFinal: Double? = null,
    val observacion: String? = null
)

@Serializable
data class AprobarEstudianteRequest(
    val estudianteId: Int,
    val salonId: Int,
    val periodoId: Int,
    val estado: String,
    val esVacacional: Boolean = false,
    val promedioFinal: Double? = null,
    val observacion: String? = null
)

@Serializable
data class AprobacionMasivaRequest(
    val salonId: Int,
    val periodoId: Int,
    val aprobaciones: List<AprobacionItemRequest>
)

@Serializable
data class AprobacionItemRequest(
    val estudianteId: Int,
    val estado: String,
    val esVacacional: Boolean = false,
    val promedioFinal: Double? = null,
    val observacion: String? = null
)

/** Resultado de `POST masivo`: cada estudiante se procesa aparte y algunos pueden fallar. */
@Serializable
data class BatchCommandResultDto(
    val total: Int = 0,
    val succeeded: Int = 0,
    val failed: Int = 0
)

/** Valores de `EstadoAprobacion` del backend (en mayúsculas: es el contrato). */
object EstadoAprobacion {
    const val APROBADO = "APROBADO"
    const val DESAPROBADO = "DESAPROBADO"
    const val PENDIENTE = "PENDIENTE"
}
