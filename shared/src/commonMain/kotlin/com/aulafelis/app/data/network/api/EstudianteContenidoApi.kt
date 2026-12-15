package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.contenido.*

interface EstudianteContenidoApi {

    suspend fun getContenidoEstudiante(
        horarioId: Int,
    ): RespuestaApi<ApiResponse<CursoContenidoDetalleDto?>>

    suspend fun registrarArchivoSemana(
        semanaId: Int,
        body: RegistrarEstudianteArchivoRequest,
    ): RespuestaApi<ApiResponse<EstudianteArchivoDto>>

    suspend fun getMisArchivosSemana(
        semanaId: Int,
    ): RespuestaApi<ApiResponse<List<EstudianteArchivoDto>>>

    suspend fun eliminarArchivoSemana(
        archivoId: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun registrarArchivoTarea(
        tareaId: Int,
        body: RegistrarEstudianteTareaArchivoRequest,
    ): RespuestaApi<ApiResponse<EstudianteTareaArchivoDto>>

    suspend fun getMisArchivosTarea(
        tareaId: Int,
    ): RespuestaApi<ApiResponse<List<EstudianteTareaArchivoDto>>>

    suspend fun eliminarArchivoTarea(
        archivoId: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    /** Publica o pasa a borrador un archivo de la propia entrega. */
    suspend fun cambiarPublicacionArchivoTarea(
        archivoId: Int,
        body: CambiarPublicacionRequest,
    ): RespuestaApi<ApiResponse<EstudianteTareaArchivoDto>>
}
