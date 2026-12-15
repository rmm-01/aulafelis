package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.PermisosGestionApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.permisos.*
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [PermisosGestionApi]. Rutas verificadas por `ContratoKtorTest`. */
class PermisosGestionApiKtor(
    private val cliente: HttpClient,
) : PermisosGestionApi {

    override suspend fun getCatalog(): RespuestaApi<ApiResponse<List<CapabilityCatalogDto>>> =
        cliente.get("api/admin/capabilities/roles/catalog").aRespuesta()

    override suspend fun getRolMatrix(): RespuestaApi<ApiResponse<List<RolCapabilityMatrixRowDto>>> =
        cliente.get("api/admin/capabilities/roles/matrix").aRespuesta()

    override suspend fun setRolCapabilities(
        rolId: Int,
        request: SetRolCapabilitiesRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/admin/capabilities/roles/$rolId/capabilities") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun getUsuarioOverview(
        entityId: Int,
        rolId: Int,
    ): RespuestaApi<ApiResponse<UsuarioCapabilityOverviewDto>> =
        cliente.get("api/admin/capabilities/users/$entityId/rol/$rolId").aRespuesta()

    override suspend fun setUsuarioOverrides(
        entityId: Int,
        rolId: Int,
        request: SetUsuarioCapabilitiesRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/admin/capabilities/users/$entityId/rol/$rolId") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun getUsuarioEffective(
        entityId: Int,
        rolId: Int,
    ): RespuestaApi<ApiResponse<List<String>>> =
        cliente.get("api/admin/capabilities/users/$entityId/rol/$rolId/effective").aRespuesta()

    override suspend fun buscarUsuarios(
        termino: String,
        rol: String?,
    ): RespuestaApi<UsuarioBusquedaResultadoDto> =
        cliente.get("api/admin/capabilities/users/search") {
            parameter("termino", termino)
            parameter("rol", rol)
        }.aRespuesta()
}
