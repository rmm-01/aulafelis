package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.CursosApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.cursos.ActualizarCursoRequest
import com.aulafelis.app.data.network.dto.cursos.CrearCursoRequest
import com.aulafelis.app.data.network.dto.cursos.CursoCompletitudDto
import com.aulafelis.app.data.network.dto.cursos.CursoListaDto
import com.aulafelis.app.data.network.dto.cursos.CursoToggleResultDto
import com.aulafelis.app.data.network.dto.cursos.CursosEstadisticasDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [CursosApi]. Rutas verificadas por `ContratoKtorTest`. */
class CursosApiKtor(
    private val cliente: HttpClient,
) : CursosApi {

    override suspend fun listar(
        search: String?,
        estado: Boolean?,
        nivel: String?,
        page: Int?,
        pageSize: Int?,
    ): RespuestaApi<ApiResponse<List<CursoListaDto>>> =
        cliente.get("api/sistema/cursos/listar") {
            parameter("search", search)
            parameter("estado", estado)
            parameter("nivel", nivel)
            parameter("page", page)
            parameter("pageSize", pageSize)
        }.aRespuesta()

    override suspend fun getEstadisticas(): RespuestaApi<ApiResponse<CursosEstadisticasDto>> =
        cliente.get("api/sistema/cursos/estadisticas").aRespuesta()

    override suspend fun getDetalle(
        id: Int,
    ): RespuestaApi<ApiResponse<CursoListaDto>> =
        cliente.get("api/sistema/cursos/$id").aRespuesta()

    override suspend fun crear(
        request: CrearCursoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/sistema/cursos/crear") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizar(
        id: Int,
        request: ActualizarCursoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/sistema/cursos/$id/actualizar") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun toggleEstado(
        id: Int,
    ): RespuestaApi<ApiResponse<CursoToggleResultDto>> =
        cliente.patch("api/sistema/cursos/$id/toggle-estado").aRespuesta()

    override suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/sistema/cursos/$id/eliminar").aRespuesta()

    override suspend fun getCompletitud(): RespuestaApi<ApiResponse<List<CursoCompletitudDto>>> =
        cliente.get("api/sistema/cursos/completitud").aRespuesta()
}
