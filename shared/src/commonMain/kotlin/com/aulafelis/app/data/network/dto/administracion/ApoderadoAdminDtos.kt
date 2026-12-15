package com.aulafelis.app.data.network.dto.administracion

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApoderadoListaDto(
    val id: Int,
    val dni: String,
    val nombreCompleto: String,
    val telefono: String? = null,
    val correo: String? = null,
    val cantidadHijos: Int = 0,
    val estado: Boolean = true,
    val rowVersion: String? = null
)

@Serializable
data class CrearApoderadoRequest(
    val dni: String,
    val nombres: String,
    val apellidos: String,
    val telefono: String? = null,
    val correo: String? = null,
    @SerialName("contraseña") val contrasena: String,
    val sedeId: Int,
    val confirmarDuplicado: Boolean = false
)

@Serializable
data class ActualizarApoderadoRequest(
    val nombres: String,
    val apellidos: String,
    val telefono: String? = null,
    val correo: String? = null,
    @SerialName("contraseña") val contrasena: String? = null,
    val estado: Boolean = true,
    val sedeId: Int,
    val confirmarDuplicado: Boolean = false,
    val rowVersion: String
)

@Serializable
data class AsignarApoderadoRequest(
    val estudianteId: Int,
    val apoderadoId: Int,
    val relacion: String? = null
)
