package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.administracion.*
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.usuarios.CambiarEstadoRequest

interface AdministracionApi {

    suspend fun listarSedes(): RespuestaApi<ApiResponse<List<SedeSimpleDto>>>

    suspend fun toggleEstado(
        rol: String,
        id: Int,
        body: CambiarEstadoRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun listarEstudiantes(
        grado: String? = null,
        seccion: String? = null,
    ): RespuestaApi<ApiResponse<List<EstudianteListaDto>>>

    suspend fun getEstudiante(
        id: Int,
    ): RespuestaApi<ApiResponse<EstudianteListaDto>>

    suspend fun crearEstudiante(
        request: CrearEstudianteRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun actualizarEstudiante(
        id: Int,
        request: ActualizarEstudianteRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun eliminarEstudiante(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun listarApoderados(): RespuestaApi<ApiResponse<List<ApoderadoListaDto>>>

    suspend fun getApoderado(
        id: Int,
    ): RespuestaApi<ApiResponse<ApoderadoListaDto>>

    suspend fun crearApoderado(
        request: CrearApoderadoRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun actualizarApoderado(
        id: Int,
        request: ActualizarApoderadoRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun eliminarApoderado(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun asignarApoderado(
        request: AsignarApoderadoRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun desasignarApoderado(
        apoderadoId: Int,
        estudianteId: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun listarProfesores(): RespuestaApi<ApiResponse<List<ProfesorListaDto>>>

    suspend fun getProfesor(
        id: Int,
    ): RespuestaApi<ApiResponse<ProfesorListaDto>>

    suspend fun crearProfesor(
        request: CrearProfesorRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun actualizarProfesor(
        id: Int,
        request: ActualizarProfesorRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun eliminarProfesor(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun listarDirectores(): RespuestaApi<ApiResponse<List<DirectorListaDto>>>

    suspend fun getDirector(
        id: Int,
    ): RespuestaApi<ApiResponse<DirectorListaDto>>

    suspend fun crearDirector(
        request: CrearDirectorRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun actualizarDirector(
        id: Int,
        request: ActualizarDirectorRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun eliminarDirector(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>
}
