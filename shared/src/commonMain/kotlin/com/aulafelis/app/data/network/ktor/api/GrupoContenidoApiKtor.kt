package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.GrupoContenidoApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.contenido.ActualizarGrupoRequest
import com.aulafelis.app.data.network.dto.contenido.AsignarEstudiantesGrupoRequest
import com.aulafelis.app.data.network.dto.contenido.CalificarGruposLoteRequest
import com.aulafelis.app.data.network.dto.contenido.ConfigurarMaxEstudiantesRequest
import com.aulafelis.app.data.network.dto.contenido.CrearGrupoRequest
import com.aulafelis.app.data.network.dto.contenido.GrupoContenidoDto
import com.aulafelis.app.data.network.dto.contenido.GruposResumenDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [GrupoContenidoApi]. Rutas verificadas por `ContratoKtorTest`. */
class GrupoContenidoApiKtor(
    private val cliente: HttpClient,
) : GrupoContenidoApi {

    override suspend fun getGrupos(
        contenidoId: Int,
    ): RespuestaApi<ApiResponse<GruposResumenDto>> =
        cliente.get("api/grupocontenido/contenido/$contenidoId").aRespuesta()

    override suspend fun crearGrupo(
        request: CrearGrupoRequest,
    ): RespuestaApi<ApiResponse<GrupoContenidoDto>> =
        cliente.post("api/grupocontenido") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizarGrupo(
        grupoId: Int,
        request: ActualizarGrupoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/grupocontenido/$grupoId") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun eliminarGrupo(
        grupoId: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/grupocontenido/$grupoId").aRespuesta()

    override suspend fun asignarEstudiantes(
        grupoId: Int,
        request: AsignarEstudiantesGrupoRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.post("api/grupocontenido/$grupoId/estudiantes") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun removerEstudiante(
        grupoId: Int,
        estudianteId: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/grupocontenido/$grupoId/estudiante/$estudianteId").aRespuesta()

    override suspend fun configurarMax(
        contenidoId: Int,
        request: ConfigurarMaxEstudiantesRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.put("api/grupocontenido/contenido/$contenidoId/config") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun calificarGruposLote(
        calificacionId: Int,
        request: CalificarGruposLoteRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.post("api/grupocontenido/$calificacionId/calificar-grupos") {
            cuerpo(request)
        }.aRespuesta()
}
