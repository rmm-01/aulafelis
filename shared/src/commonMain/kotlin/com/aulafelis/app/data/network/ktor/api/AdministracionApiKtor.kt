package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.AdministracionApi
import com.aulafelis.app.data.network.dto.administracion.*
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.usuarios.CambiarEstadoRequest
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.http.encodeURLPathPart

/** Implementación Ktor de [AdministracionApi]. Rutas verificadas por `ContratoKtorTest`. */
class AdministracionApiKtor(
    private val cliente: HttpClient,
) : AdministracionApi {

    override suspend fun listarSedes(): RespuestaApi<ApiResponse<List<SedeSimpleDto>>> =
        cliente.get("api/sistema/sedes").aRespuesta()

    override suspend fun toggleEstado(
        rol: String,
        id: Int,
        body: CambiarEstadoRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.patch("api/sistema/usuarios/${rol.encodeURLPathPart()}/$id/estado") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun listarEstudiantes(
        grado: String?,
        seccion: String?,
    ): RespuestaApi<ApiResponse<List<EstudianteListaDto>>> =
        cliente.get("api/administracion/estudiantes/listar") {
            parameter("grado", grado)
            parameter("seccion", seccion)
        }.aRespuesta()

    override suspend fun getEstudiante(
        id: Int,
    ): RespuestaApi<ApiResponse<EstudianteListaDto>> =
        cliente.get("api/administracion/estudiantes/$id").aRespuesta()

    override suspend fun crearEstudiante(
        request: CrearEstudianteRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.post("api/administracion/estudiantes/crear") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizarEstudiante(
        id: Int,
        request: ActualizarEstudianteRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.put("api/administracion/estudiantes/$id/actualizar") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun eliminarEstudiante(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/administracion/estudiantes/$id/eliminar").aRespuesta()

    override suspend fun listarApoderados(): RespuestaApi<ApiResponse<List<ApoderadoListaDto>>> =
        cliente.get("api/administracion/apoderados/listar").aRespuesta()

    override suspend fun getApoderado(
        id: Int,
    ): RespuestaApi<ApiResponse<ApoderadoListaDto>> =
        cliente.get("api/administracion/apoderados/$id").aRespuesta()

    override suspend fun crearApoderado(
        request: CrearApoderadoRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.post("api/administracion/apoderados/crear") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizarApoderado(
        id: Int,
        request: ActualizarApoderadoRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.put("api/administracion/apoderados/$id/actualizar") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun eliminarApoderado(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/administracion/apoderados/$id/eliminar").aRespuesta()

    override suspend fun asignarApoderado(
        request: AsignarApoderadoRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.post("api/administracion/apoderados/asignar-estudiante") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun desasignarApoderado(
        apoderadoId: Int,
        estudianteId: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/administracion/apoderados/$apoderadoId/estudiante/$estudianteId").aRespuesta()

    override suspend fun listarProfesores(): RespuestaApi<ApiResponse<List<ProfesorListaDto>>> =
        cliente.get("api/administracion/profesores/listar").aRespuesta()

    override suspend fun getProfesor(
        id: Int,
    ): RespuestaApi<ApiResponse<ProfesorListaDto>> =
        cliente.get("api/administracion/profesores/$id").aRespuesta()

    override suspend fun crearProfesor(
        request: CrearProfesorRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.post("api/administracion/profesores/crear") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizarProfesor(
        id: Int,
        request: ActualizarProfesorRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.put("api/administracion/profesores/$id/actualizar") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun eliminarProfesor(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/administracion/profesores/$id/eliminar").aRespuesta()

    override suspend fun listarDirectores(): RespuestaApi<ApiResponse<List<DirectorListaDto>>> =
        cliente.get("api/administracion/directores/listar").aRespuesta()

    override suspend fun getDirector(
        id: Int,
    ): RespuestaApi<ApiResponse<DirectorListaDto>> =
        cliente.get("api/administracion/directores/$id").aRespuesta()

    override suspend fun crearDirector(
        request: CrearDirectorRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.post("api/administracion/directores/crear") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizarDirector(
        id: Int,
        request: ActualizarDirectorRequest,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.put("api/administracion/directores/$id/actualizar") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun eliminarDirector(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/administracion/directores/$id/eliminar").aRespuesta()
}
