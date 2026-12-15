package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.dto.permisos.*
import kotlinx.serialization.json.JsonElement

interface CapabilitiesCatalogApi {

    suspend fun listar(): RespuestaApi<ApiResponse<List<CapabilityCatalogDto>>>

    suspend fun crear(
        request: CreateCapabilityRequest,
    ): RespuestaApi<ApiResponse<CapabilityCatalogDto>>

    suspend fun actualizar(
        id: Int,
        request: UpdateCapabilityRequest,
    ): RespuestaApi<ApiResponse<CapabilityCatalogDto>>

    suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>>
}
