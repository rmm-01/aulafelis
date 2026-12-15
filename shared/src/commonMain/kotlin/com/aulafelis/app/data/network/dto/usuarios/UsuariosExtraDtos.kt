package com.aulafelis.app.data.network.dto.usuarios

import kotlinx.serialization.Serializable

@Serializable
data class CredencialExportDto(
    val nombreCompleto: String = "",
    val dni: String = "",
    val contrasena: String? = null,
    val grado: String? = null,
    val seccion: String? = null
)

@Serializable
data class ImportarEstudianteItemDto(
    val fila: Int = 0,
    val apellidos: String = "",
    val nombres: String = "",
    val dni: String? = null,
    val grado: String? = null,
    val seccion: String? = null
)

@Serializable
data class ImportarEstudiantesRequest(
    val estudiantes: List<ImportarEstudianteItemDto>
)

@Serializable
data class ImportarEstudiantesResponseDto(
    val creados: Int = 0,
    val actualizados: Int = 0,
    val rechazados: Int = 0,
    val errores: List<ImportarEstudianteErrorDto> = emptyList()
)

@Serializable
data class ImportarEstudianteErrorDto(
    val fila: Int = 0,
    val nombre: String = "",
    val dni: String = "",
    val razon: String = ""
)

@Serializable
data class CorreoApoderadoRepetidoDto(
    val correo: String = "",
    val cantidad: Int = 0
)

@Serializable
data class SedeSimpleDto(
    val id: Int,
    val nombre: String
)
