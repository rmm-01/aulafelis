package com.aulafelis.app.data.network.dto.administracion

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfesorListaDto(
    val id: Int,
    val dni: String = "",
    val nombreCompleto: String = "",
    val sede: String? = null,
    val estado: Boolean = true,
    val rowVersion: String? = null
)

@Serializable
data class CrearProfesorRequest(
    val dni: String,
    val nombres: String,
    val apellidos: String,
    val sedeId: Int,
    @SerialName("contraseña") val contrasena: String,
    val confirmarDuplicado: Boolean = false
)

@Serializable
data class ActualizarProfesorRequest(
    val nombres: String,
    val apellidos: String,
    val sedeId: Int,
    @SerialName("contraseña") val contrasena: String? = null,
    val estado: Boolean = true,
    val confirmarDuplicado: Boolean = false,
    val rowVersion: String
)
