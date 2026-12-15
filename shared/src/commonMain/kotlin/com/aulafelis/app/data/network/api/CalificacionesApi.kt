package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.calificaciones.*
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.inicio.CalificacionPendienteProfesorDto
import com.aulafelis.app.data.network.dto.inicio.PlazoCalificacionProfesorDto

interface CalificacionesApi {

    suspend fun getMisNotas(): RespuestaApi<ApiResponse<List<EstudianteMisNotasDto>>>

    /** Profesor: evaluaciones con estudiantes aún sin nota. */
    suspend fun getPendientes(): RespuestaApi<ApiResponse<List<CalificacionPendienteProfesorDto>>>

    /** Profesor: evaluaciones cuya ventana de edición cierra en los próximos días. */
    suspend fun getPorCongelarse(): RespuestaApi<ApiResponse<List<PlazoCalificacionProfesorDto>>>

    suspend fun getCalificacionesPorContenido(
        contenidoId: Int,
    ): RespuestaApi<ApiResponse<List<CalificacionConNotasDto>>>

    suspend fun getPeriodos(
        contenidoId: Int,
    ): RespuestaApi<ApiResponse<List<PeriodoCalificacionDto>>>

    suspend fun getNotasSalon(
        salonId: Int,
        cursoId: Int,
    ): RespuestaApi<ApiResponse<SalonNotasResumenDto>>

    suspend fun calificarLote(
        calificacionId: Int,
        body: CalificarLoteDto,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun actualizarNota(
        notaId: Int,
        body: ActualizarNotaDto,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun descargarBoletin(
        estudianteId: Int,
        salonId: Int,
    ): RespuestaApi<ByteArray>

    suspend fun descargarBoletinSalon(
        salonId: Int,
    ): RespuestaApi<ByteArray>

    suspend fun crearCalificacion(
        body: CrearCalificacionDto,
    ): RespuestaApi<ApiResponse<CalificacionConNotasDto>>

    suspend fun eliminarCalificacion(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun cambiarTipo(
        id: Int,
        body: CambiarTipoCalificacionDto,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun eliminarNotaEstudiante(
        calificacionId: Int,
        estudianteId: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun crearPeriodo(
        body: CrearPeriodoDto,
    ): RespuestaApi<ApiResponse<PeriodoCalificacionDto>>

    suspend fun eliminarPeriodo(
        periodoId: Int,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun descargarBoletinExcel(
        estudianteId: Int,
        salonId: Int,
    ): RespuestaApi<ByteArray>

    suspend fun descargarBoletinSalonExcel(
        salonId: Int,
    ): RespuestaApi<ByteArray>

    /** Peso ya usado y cupo restante (fracciones de 1) del contenido, para no exceder el 100 %. */
    suspend fun getCupoPeso(
        contenidoId: Int,
    ): RespuestaApi<ApiResponse<CupoPesoDto>>

    /** Qué pasaría con las notas si la evaluación cambia de modalidad, antes de confirmarlo. */
    suspend fun getImpactoCambioTipo(
        id: Int,
        esGrupal: Boolean,
    ): RespuestaApi<ApiResponse<ImpactoCambioTipoDto>>
}
