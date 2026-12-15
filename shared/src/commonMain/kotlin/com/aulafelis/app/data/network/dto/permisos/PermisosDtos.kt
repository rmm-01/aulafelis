package com.aulafelis.app.data.network.dto.permisos

import kotlinx.serialization.Serializable

@Serializable
data class CapabilityCatalogDto(
    val id: Int,
    val codigo: String,
    val nombre: String,
    val modulo: String,
    val descripcion: String? = null,
    val orden: Int = 0
)

@Serializable
data class CreateCapabilityRequest(
    val codigo: String,
    val nombre: String,
    val modulo: String,
    val descripcion: String? = null
)

@Serializable
data class UpdateCapabilityRequest(
    val nombre: String,
    val modulo: String,
    val descripcion: String? = null,
    val orden: Int? = null
)

@Serializable
data class RolCapabilityMatrixRowDto(
    val rolId: Int,
    val rolNombre: String,
    val capabilityIds: List<Int>
)

@Serializable
data class SetRolCapabilitiesRequest(
    val capabilityIds: List<Int>
)

@Serializable
data class UsuarioCapabilityOverviewDto(
    val entityId: Int,
    val rolId: Int,
    val inheritedCapabilityIds: List<Int>,
    val grantIds: List<Int>,
    val denyIds: List<Int>
)

@Serializable
data class SetUsuarioCapabilitiesRequest(
    val grants: List<Int>,
    val denies: List<Int>
)

@Serializable
data class UsuarioBusquedaDto(
    val id: Long,
    val nombreCompleto: String,
    val rol: String,
    val dni: String? = null
)

@Serializable
data class UsuarioBusquedaResultadoDto(
    val usuarios: List<UsuarioBusquedaDto>,
    val total: Int
)
