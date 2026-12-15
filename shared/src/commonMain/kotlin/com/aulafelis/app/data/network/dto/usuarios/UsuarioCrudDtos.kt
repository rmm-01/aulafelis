package com.aulafelis.app.data.network.dto.usuarios

import kotlinx.serialization.Serializable

@Serializable
data class CambiarEstadoRequest(
    val estado: Boolean
)

@Serializable
data class CrearUsuarioRequest(
    val dni: String,
    val nombres: String,
    val apellidos: String,
    val contrasena: String,
    val rol: String,
    val sedeId: Int? = null,
    val telefono: String? = null,
    val correo: String? = null,
    val fechaNacimiento: String? = null,
    val grado: String? = null,
    val seccion: String? = null,
    val nombreApoderado: String? = null,
    val telefonoApoderado: String? = null,
    val correoApoderado: String? = null,
    val confirmarDuplicado: Boolean = false
)

@Serializable
data class ActualizarUsuarioRequest(
    val dni: String,
    val nombres: String,
    val apellidos: String,
    val contrasena: String? = null,
    val estado: Boolean = true,
    val sedeId: Int? = null,
    val telefono: String? = null,
    val correo: String? = null,
    val fechaNacimiento: String? = null,
    val grado: String? = null,
    val seccion: String? = null,
    val nombreApoderado: String? = null,
    val telefonoApoderado: String? = null,
    val correoApoderado: String? = null,
    val confirmarDuplicado: Boolean = false,
    val rowVersion: String
)
