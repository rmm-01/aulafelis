package com.aulafelis.app.data.network.dto.administracion

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EstudianteListaDto(
    val id: Int,
    val dni: String,
    val nombreCompleto: String,
    val fechaNacimiento: String? = null,
    val grado: String? = null,
    val seccion: String? = null,
    val sede: String? = null,
    val telefonoApoderado: String? = null,
    val estado: Boolean = true,
    val rowVersion: String? = null
)

@Serializable
data class CrearEstudianteRequest(
    val dni: String,
    val nombres: String,
    val apellidos: String,
    val fechaNacimiento: String? = null,
    val grado: String? = null,
    val seccion: String? = null,
    val sedeId: Int,
    val nombreApoderado: String? = null,
    val telefonoApoderado: String? = null,
    val correoApoderado: String? = null,
    @SerialName("contraseña") val contrasena: String? = null,
    val confirmarDuplicado: Boolean = false
)

@Serializable
data class ActualizarEstudianteRequest(
    val nombres: String,
    val apellidos: String,
    val fechaNacimiento: String? = null,
    val grado: String? = null,
    val seccion: String? = null,
    val sedeId: Int,
    val nombreApoderado: String? = null,
    val telefonoApoderado: String? = null,
    val correoApoderado: String? = null,
    @SerialName("contraseña") val contrasena: String? = null,
    val estado: Boolean = true,
    val confirmarDuplicado: Boolean = false,
    val rowVersion: String
)
