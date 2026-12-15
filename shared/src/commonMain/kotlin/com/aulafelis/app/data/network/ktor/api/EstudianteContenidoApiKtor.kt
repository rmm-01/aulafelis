package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.EstudianteContenidoApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.contenido.*
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.patch
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post

/** Implementación Ktor de [EstudianteContenidoApi]. Rutas verificadas por `ContratoKtorTest`. */
class EstudianteContenidoApiKtor(
    private val cliente: HttpClient,
) : EstudianteContenidoApi {

    override suspend fun getContenidoEstudiante(
        horarioId: Int,
    ): RespuestaApi<ApiResponse<CursoContenidoDetalleDto?>> =
        cliente.get("api/EstudianteCurso/horario/$horarioId/contenido").aRespuesta()

    override suspend fun registrarArchivoSemana(
        semanaId: Int,
        body: RegistrarEstudianteArchivoRequest,
    ): RespuestaApi<ApiResponse<EstudianteArchivoDto>> =
        cliente.post("api/EstudianteCurso/semana/$semanaId/archivo") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun getMisArchivosSemana(
        semanaId: Int,
    ): RespuestaApi<ApiResponse<List<EstudianteArchivoDto>>> =
        cliente.get("api/EstudianteCurso/semana/$semanaId/mis-archivos").aRespuesta()

    override suspend fun eliminarArchivoSemana(
        archivoId: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/EstudianteCurso/archivo/$archivoId").aRespuesta()

    override suspend fun registrarArchivoTarea(
        tareaId: Int,
        body: RegistrarEstudianteTareaArchivoRequest,
    ): RespuestaApi<ApiResponse<EstudianteTareaArchivoDto>> =
        cliente.post("api/EstudianteCurso/tarea/$tareaId/archivo") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun getMisArchivosTarea(
        tareaId: Int,
    ): RespuestaApi<ApiResponse<List<EstudianteTareaArchivoDto>>> =
        cliente.get("api/EstudianteCurso/tarea/$tareaId/mis-archivos").aRespuesta()

    override suspend fun eliminarArchivoTarea(
        archivoId: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/EstudianteCurso/tarea-archivo/$archivoId").aRespuesta()

    override suspend fun cambiarPublicacionArchivoTarea(
        archivoId: Int,
        body: CambiarPublicacionRequest,
    ): RespuestaApi<ApiResponse<EstudianteTareaArchivoDto>> =
        cliente.patch("api/EstudianteCurso/tarea-archivo/$archivoId/publicacion") {
            cuerpo(body)
        }.aRespuesta()
}
