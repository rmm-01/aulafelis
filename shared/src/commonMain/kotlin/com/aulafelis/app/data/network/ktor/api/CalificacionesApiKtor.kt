package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.CalificacionesApi
import com.aulafelis.app.data.network.dto.calificaciones.*
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.inicio.CalificacionPendienteProfesorDto
import com.aulafelis.app.data.network.dto.inicio.PlazoCalificacionProfesorDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put

/** Implementación Ktor de [CalificacionesApi]. Rutas verificadas por `ContratoKtorTest`. */
class CalificacionesApiKtor(
    private val cliente: HttpClient,
) : CalificacionesApi {

    override suspend fun getMisNotas(): RespuestaApi<ApiResponse<List<EstudianteMisNotasDto>>> =
        cliente.get("api/EstudianteCurso/mis-notas").aRespuesta()

    override suspend fun getPendientes(): RespuestaApi<ApiResponse<List<CalificacionPendienteProfesorDto>>> =
        cliente.get("api/Calificacion/pendientes").aRespuesta()

    override suspend fun getPorCongelarse(): RespuestaApi<ApiResponse<List<PlazoCalificacionProfesorDto>>> =
        cliente.get("api/Calificacion/por-congelarse").aRespuesta()

    override suspend fun getCalificacionesPorContenido(
        contenidoId: Int,
    ): RespuestaApi<ApiResponse<List<CalificacionConNotasDto>>> =
        cliente.get("api/Calificacion/contenido/$contenidoId").aRespuesta()

    override suspend fun getPeriodos(
        contenidoId: Int,
    ): RespuestaApi<ApiResponse<List<PeriodoCalificacionDto>>> =
        cliente.get("api/Calificacion/periodos/$contenidoId").aRespuesta()

    override suspend fun getNotasSalon(
        salonId: Int,
        cursoId: Int,
    ): RespuestaApi<ApiResponse<SalonNotasResumenDto>> =
        cliente.get("api/Calificacion/salon/$salonId/curso/$cursoId").aRespuesta()

    override suspend fun calificarLote(
        calificacionId: Int,
        body: CalificarLoteDto,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.post("api/Calificacion/$calificacionId/calificar") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun actualizarNota(
        notaId: Int,
        body: ActualizarNotaDto,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.put("api/Calificacion/nota/$notaId") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun descargarBoletin(
        estudianteId: Int,
        salonId: Int,
    ): RespuestaApi<ByteArray> =
        cliente.get("api/boletanotas/estudiante/$estudianteId") {
            parameter("salonId", salonId)
        }.aRespuesta()

    override suspend fun descargarBoletinSalon(
        salonId: Int,
    ): RespuestaApi<ByteArray> =
        cliente.get("api/boletanotas/salon/$salonId").aRespuesta()

    override suspend fun crearCalificacion(
        body: CrearCalificacionDto,
    ): RespuestaApi<ApiResponse<CalificacionConNotasDto>> =
        cliente.post("api/Calificacion") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun eliminarCalificacion(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/Calificacion/$id").aRespuesta()

    override suspend fun cambiarTipo(
        id: Int,
        body: CambiarTipoCalificacionDto,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.put("api/Calificacion/$id/tipo") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun eliminarNotaEstudiante(
        calificacionId: Int,
        estudianteId: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/Calificacion/$calificacionId/estudiante/$estudianteId").aRespuesta()

    override suspend fun crearPeriodo(
        body: CrearPeriodoDto,
    ): RespuestaApi<ApiResponse<PeriodoCalificacionDto>> =
        cliente.post("api/Calificacion/periodo") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun eliminarPeriodo(
        periodoId: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/Calificacion/periodo/$periodoId").aRespuesta()

    override suspend fun descargarBoletinExcel(
        estudianteId: Int,
        salonId: Int,
    ): RespuestaApi<ByteArray> =
        cliente.get("api/boletanotas/estudiante/$estudianteId/excel") {
            parameter("salonId", salonId)
        }.aRespuesta()

    override suspend fun descargarBoletinSalonExcel(
        salonId: Int,
    ): RespuestaApi<ByteArray> =
        cliente.get("api/boletanotas/salon/$salonId/excel").aRespuesta()

    override suspend fun getCupoPeso(
        contenidoId: Int,
    ): RespuestaApi<ApiResponse<CupoPesoDto>> =
        cliente.get("api/Calificacion/contenido/$contenidoId/cupo-peso").aRespuesta()

    override suspend fun getImpactoCambioTipo(
        id: Int,
        esGrupal: Boolean,
    ): RespuestaApi<ApiResponse<ImpactoCambioTipoDto>> =
        cliente.get("api/Calificacion/$id/tipo/impacto") {
            parameter("esGrupal", esGrupal)
        }.aRespuesta()
}
