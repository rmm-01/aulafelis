package com.aulafelis.app.data.network.dto.permisos

import kotlinx.serialization.Serializable

@Serializable
data class SalonParaSaludDto(
    val id: Int,
    val descripcion: String,
    val cantidadEstudiantes: Int = 0
)

@Serializable
data class StudentForHealthDto(
    val id: Int,
    val dni: String? = null,
    val nombreCompleto: String,
    val tieneEntradaHoy: Boolean = false
)

@Serializable
data class SymptomDto(
    val codigo: String,
    val nombre: String
)

@Serializable
data class PermisoSaludSalidaListaDto(
    val id: Int,
    val estudianteId: Int,
    val estudianteNombre: String,
    val fecha: String,
    val horaSalida: String,
    val sintomas: List<String> = emptyList(),
    val sintomasDisplay: String = "",
    val sintomaDetalle: String? = null,
    val observacion: String? = null,
    val profesorNombre: String,
    val estado: Boolean = true
)

@Serializable
data class JustificacionSaludDiaDto(
    val fecha: String,
    val estadoOriginal: String
)

@Serializable
data class JustificacionSaludListaDto(
    val id: Int,
    val estudianteId: Int,
    val estudianteNombre: String,
    val documentoUrl: String,
    val documentoNombre: String,
    val observacion: String? = null,
    val dias: List<JustificacionSaludDiaDto> = emptyList(),
    val profesorNombre: String,
    val fechaRegistro: String,
    val estado: Boolean = true
)

@Serializable
data class HealthPermissionSummaryDto(
    val permisosSalida: List<PermisoSaludSalidaListaDto> = emptyList(),
    val justificaciones: List<JustificacionSaludListaDto> = emptyList()
)

@Serializable
data class CrearPermisoSaludSalidaDto(
    val estudianteId: Int,
    val salonId: Int,
    val sintomas: List<String>,
    val sintomaDetalle: String? = null,
    val observacion: String? = null
)
