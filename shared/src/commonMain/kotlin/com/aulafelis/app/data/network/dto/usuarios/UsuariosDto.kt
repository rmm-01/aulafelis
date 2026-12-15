package com.aulafelis.app.data.network.dto.usuarios

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
data class UsuarioListItemDto(
    val id: Int,
    @SerialName("dNI") @JsonNames("DNI", "dni") val dni: String?,
    val nombreCompleto: String,
    val correo: String?,
    val rol: String,
    val estado: Boolean,
    @SerialName("salonNombre") @JsonNames("salon") val salon: String? = null,
    val salonesNombres: List<String>? = null,
    val salonId: Int? = null,
    val sedeId: Int? = null,
    val sedeNombre: String? = null,
    val telefono: String? = null,
    val fechaRegistro: String? = null,
    val nombres: String? = null,
    val apellidos: String? = null,
    val nombreApoderado: String? = null,
    val telefonoApoderado: String? = null,
    val correoApoderado: String? = null
)


@Serializable
data class UsuariosStatsDto(
    @SerialName("totalUsuarios") val total: Int = 0,
    @SerialName("totalDirectores") val directores: Int = 0,
    @SerialName("totalAsistentesAdministrativos") val asistentesAdmin: Int = 0,
    @SerialName("totalPromotores") val promotores: Int = 0,
    @SerialName("totalCoordinadoresAcademicos") val coordinadores: Int = 0,
    @SerialName("totalProfesores") val profesores: Int = 0,
    @SerialName("totalEstudiantes") val estudiantes: Int = 0,
    @SerialName("totalApoderados") val apoderados: Int = 0,
    @SerialName("usuariosActivos") val activos: Int = 0,
    @SerialName("usuariosInactivos") val inactivos: Int = 0
)

@Serializable
data class UsuarioDetalleDto(
    val id: Int,
    @SerialName("dNI") @JsonNames("DNI", "dni") val dni: String?,
    val nombreCompleto: String,
    val correo: String?,
    val telefono: String?,
    val rol: String,
    val estado: Boolean,
    @SerialName("salonNombre") @JsonNames("salon") val salon: String? = null,
    val salonesNombres: List<String>? = null,
    val sedeId: Int? = null,
    val sedeNombre: String? = null,
    val fechaRegistro: String? = null,
    val fechaNacimiento: String? = null,
    val usuarioRegistro: String? = null,
    val direccion: String? = null,
    val grado: String? = null,
    val seccion: String? = null,
    val salonId: Int? = null,
    val nombres: String? = null,
    val apellidos: String? = null,
    val rowVersion: String? = null
)
