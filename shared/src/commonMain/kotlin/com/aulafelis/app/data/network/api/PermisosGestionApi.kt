package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.permisos.*
import kotlinx.serialization.json.JsonElement

interface PermisosGestionApi {

    suspend fun getCatalog(): RespuestaApi<ApiResponse<List<CapabilityCatalogDto>>>

    suspend fun getRolMatrix(): RespuestaApi<ApiResponse<List<RolCapabilityMatrixRowDto>>>

    suspend fun setRolCapabilities(
        rolId: Int,
        request: SetRolCapabilitiesRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun getUsuarioOverview(
        entityId: Int,
        rolId: Int,
    ): RespuestaApi<ApiResponse<UsuarioCapabilityOverviewDto>>

    suspend fun setUsuarioOverrides(
        entityId: Int,
        rolId: Int,
        request: SetUsuarioCapabilitiesRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun getUsuarioEffective(
        entityId: Int,
        rolId: Int,
    ): RespuestaApi<ApiResponse<List<String>>>

    suspend fun buscarUsuarios(
        termino: String,
        rol: String? = null,
    ): RespuestaApi<UsuarioBusquedaResultadoDto>
}
