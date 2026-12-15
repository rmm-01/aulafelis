package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ContenidoCursoApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.contenido.*
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import kotlinx.serialization.json.JsonElement
import io.ktor.client.request.put

/** Implementación Ktor de [ContenidoCursoApi]. Rutas verificadas por `ContratoKtorTest`. */
class ContenidoCursoApiKtor(
    private val cliente: HttpClient,
) : ContenidoCursoApi {

    override suspend fun getContenidoProfesor(
        horarioId: Int,
    ): RespuestaApi<ApiResponse<CursoContenidoDetalleDto?>> =
        cliente.get("api/CursoContenido/horario/$horarioId").aRespuesta()

    override suspend fun crearContenido(
        body: CrearCursoContenidoRequest,
    ): RespuestaApi<ApiResponse<CursoContenidoDetalleDto>> =
        cliente.post("api/CursoContenido") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun actualizarSemana(
        semanaId: Int,
        body: ActualizarSemanaRequest,
    ): RespuestaApi<ApiResponse<CursoContenidoSemanaDto>> =
        cliente.put("api/CursoContenido/semana/$semanaId") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun registrarArchivoSemana(
        semanaId: Int,
        body: RegistrarArchivoRequest,
    ): RespuestaApi<ApiResponse<CursoContenidoArchivoDto>> =
        cliente.post("api/CursoContenido/semana/$semanaId/archivo") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun eliminarArchivoSemana(
        archivoId: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/CursoContenido/archivo/$archivoId").aRespuesta()

    override suspend fun crearTarea(
        semanaId: Int,
        body: CrearTareaRequest,
    ): RespuestaApi<ApiResponse<CursoContenidoTareaDto>> =
        cliente.post("api/CursoContenido/semana/$semanaId/tarea") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun actualizarTarea(
        tareaId: Int,
        body: ActualizarTareaRequest,
    ): RespuestaApi<ApiResponse<CursoContenidoTareaDto>> =
        cliente.put("api/CursoContenido/tarea/$tareaId") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun eliminarTarea(
        tareaId: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/CursoContenido/tarea/$tareaId").aRespuesta()

    override suspend fun registrarArchivoTarea(
        tareaId: Int,
        body: RegistrarArchivoRequest,
    ): RespuestaApi<ApiResponse<TareaArchivoDto>> =
        cliente.post("api/CursoContenido/tarea/$tareaId/archivo") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun eliminarArchivoTarea(
        archivoId: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/CursoContenido/tarea-archivo/$archivoId").aRespuesta()

    override suspend fun getArchivosEstudiantes(
        contenidoId: Int,
    ): RespuestaApi<ApiResponse<List<SemanaEstudianteArchivosDto>>> =
        cliente.get("api/CursoContenido/$contenidoId/archivos-estudiantes").aRespuesta()

    override suspend fun getArchivosTareaEstudiantes(
        tareaId: Int,
    ): RespuestaApi<ApiResponse<List<EstudianteTareaArchivosGroupDto>>> =
        cliente.get("api/CursoContenido/tarea/$tareaId/archivos-estudiantes").aRespuesta()

    override suspend fun cambiarPublicacion(
        tipo: String,
        id: Int,
        body: CambiarPublicacionRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.patch("api/CursoContenido/$tipo/$id/publicacion") {
            cuerpo(body)
        }.aRespuesta()
}
