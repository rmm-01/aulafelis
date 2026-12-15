package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.contenido.*
import kotlinx.serialization.json.JsonElement

interface ContenidoCursoApi {

    suspend fun getContenidoProfesor(
        horarioId: Int,
    ): RespuestaApi<ApiResponse<CursoContenidoDetalleDto?>>

    suspend fun crearContenido(
        body: CrearCursoContenidoRequest,
    ): RespuestaApi<ApiResponse<CursoContenidoDetalleDto>>

    suspend fun actualizarSemana(
        semanaId: Int,
        body: ActualizarSemanaRequest,
    ): RespuestaApi<ApiResponse<CursoContenidoSemanaDto>>

    suspend fun registrarArchivoSemana(
        semanaId: Int,
        body: RegistrarArchivoRequest,
    ): RespuestaApi<ApiResponse<CursoContenidoArchivoDto>>

    suspend fun eliminarArchivoSemana(
        archivoId: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun crearTarea(
        semanaId: Int,
        body: CrearTareaRequest,
    ): RespuestaApi<ApiResponse<CursoContenidoTareaDto>>

    suspend fun actualizarTarea(
        tareaId: Int,
        body: ActualizarTareaRequest,
    ): RespuestaApi<ApiResponse<CursoContenidoTareaDto>>

    suspend fun eliminarTarea(
        tareaId: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun registrarArchivoTarea(
        tareaId: Int,
        body: RegistrarArchivoRequest,
    ): RespuestaApi<ApiResponse<TareaArchivoDto>>

    suspend fun eliminarArchivoTarea(
        archivoId: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun getArchivosEstudiantes(
        contenidoId: Int,
    ): RespuestaApi<ApiResponse<List<SemanaEstudianteArchivosDto>>>

    suspend fun getArchivosTareaEstudiantes(
        tareaId: Int,
    ): RespuestaApi<ApiResponse<List<EstudianteTareaArchivosGroupDto>>>

    /** Publica o pasa a borrador. [tipo] es el segmento de la ruta: `semana`, `archivo`, `tarea`
     * o `tarea-archivo`. La respuesta se ignora: la pantalla recarga el contenido. */
    suspend fun cambiarPublicacion(
        tipo: String,
        id: Int,
        body: CambiarPublicacionRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>
}
