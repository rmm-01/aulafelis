package com.aulafelis.app.data.network.dto.explicaciones

import kotlinx.serialization.Serializable

@Serializable
data class ResolverExplicacionesRequest(
    val anclas: List<String>
)

@Serializable
data class ExplicacionAdminDto(
    val id: Int,
    val ancla: String,
    val rolId: Int? = null,
    val rolNombre: String? = null,
    val texto: String,
    val capabilityId: Int? = null,
    val capabilityCodigo: String? = null,
    val estado: Boolean,
    val rowVersion: String
)

@Serializable
data class CrearExplicacionRequest(
    val ancla: String,
    val rolId: Int? = null,
    val texto: String,
    val capabilityId: Int? = null
)

@Serializable
data class ActualizarExplicacionRequest(
    val ancla: String,
    val rolId: Int? = null,
    val texto: String,
    val capabilityId: Int? = null,
    val rowVersion: String
)
