package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.CapabilitiesCatalogApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.permisos.*
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [CapabilitiesCatalogApi]. Rutas verificadas por `ContratoKtorTest`. */
class CapabilitiesCatalogApiKtor(
    private val cliente: HttpClient,
) : CapabilitiesCatalogApi {

    override suspend fun listar(): RespuestaApi<ApiResponse<List<CapabilityCatalogDto>>> =
        cliente.get("api/admin/capabilities/roles/catalog").aRespuesta()

    override suspend fun crear(
        request: CreateCapabilityRequest,
    ): RespuestaApi<ApiResponse<CapabilityCatalogDto>> =
        cliente.post("api/admin/capabilities/catalog") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizar(
        id: Int,
        request: UpdateCapabilityRequest,
    ): RespuestaApi<ApiResponse<CapabilityCatalogDto>> =
        cliente.patch("api/admin/capabilities/catalog/$id") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.delete("api/admin/capabilities/catalog/$id").aRespuesta()
}
