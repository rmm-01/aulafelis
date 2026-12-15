package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ExplicacionAdminApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.explicaciones.ActualizarExplicacionRequest
import com.aulafelis.app.data.network.dto.explicaciones.CrearExplicacionRequest
import com.aulafelis.app.data.network.dto.explicaciones.ExplicacionAdminDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put

/** Implementación Ktor de [ExplicacionAdminApi]. Rutas verificadas por `ContratoKtorTest`. */
class ExplicacionAdminApiKtor(
    private val cliente: HttpClient,
) : ExplicacionAdminApi {

    override suspend fun listar(): RespuestaApi<ApiResponse<List<ExplicacionAdminDto>>> =
        cliente.get("api/admin/explicaciones").aRespuesta()

    override suspend fun getPorId(id: Int): RespuestaApi<ApiResponse<ExplicacionAdminDto>> =
        cliente.get("api/admin/explicaciones/$id").aRespuesta()

    override suspend fun crear(request: CrearExplicacionRequest): RespuestaApi<ApiResponse<ExplicacionAdminDto>> =
        cliente.post("api/admin/explicaciones") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizar(
        id: Int,
        request: ActualizarExplicacionRequest,
    ): RespuestaApi<ApiResponse<ExplicacionAdminDto>> =
        cliente.put("api/admin/explicaciones/$id") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun eliminar(id: Int): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/admin/explicaciones/$id").aRespuesta()
}
