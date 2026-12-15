package com.aulanova.app.data.network.ktor.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.api.RolesApi
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.dto.roles.RolDto
import com.aulanova.app.data.network.ktor.aRespuesta
import io.ktor.client.HttpClient
import io.ktor.client.request.get

/** Implementación Ktor de [RolesApi]. Rutas verificadas por `ContratoKtorTest`. */
class RolesApiKtor(
    private val cliente: HttpClient,
) : RolesApi {

    override suspend fun getRoles(): RespuestaApi<ApiResponse<List<RolDto>>> =
        cliente.get("api/roles").aRespuesta()
}
