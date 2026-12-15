package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.AsistenciaAdminApi
import com.aulafelis.app.data.network.dto.asistencia.*
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [AsistenciaAdminApi]. Rutas verificadas por `ContratoKtorTest`. */
class AsistenciaAdminApiKtor(
    private val cliente: HttpClient,
) : AsistenciaAdminApi {

    override suspend fun getAsistenciaDia(
        fecha: String,
        sedeId: Int,
        search: String?,
        tipoPersona: String?,
    ): RespuestaApi<ApiResponse<List<AsistenciaAdminListaDto>>> =
        cliente.get("api/asistencia-admin/dia") {
            parameter("fecha", fecha)
            parameter("sedeId", sedeId)
            parameter("search", search)
            parameter("tipoPersona", tipoPersona)
        }.aRespuesta()

    override suspend fun getEstadisticas(
        fecha: String,
        sedeId: Int,
        tipoPersona: String?,
    ): RespuestaApi<ApiResponse<AsistenciaAdminEstadisticasDto>> =
        cliente.get("api/asistencia-admin/estadisticas") {
            parameter("fecha", fecha)
            parameter("sedeId", sedeId)
            parameter("tipoPersona", tipoPersona)
        }.aRespuesta()

    override suspend fun getPersonas(
        sedeId: Int,
        search: String?,
        tipoPersona: String?,
    ): RespuestaApi<ApiResponse<List<PersonaParaSeleccionDto>>> =
        cliente.get("api/asistencia-admin/personas") {
            parameter("sedeId", sedeId)
            parameter("search", search)
            parameter("tipoPersona", tipoPersona)
        }.aRespuesta()

    override suspend fun crearEntrada(
        body: CrearEntradaManualRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/asistencia-admin/entrada") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun crearSalida(
        body: CrearSalidaManualRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/asistencia-admin/salida") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun crearCompleta(
        body: CrearAsistenciaCompletaRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/asistencia-admin/completa") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun actualizarHoras(
        id: Int,
        body: ActualizarHorasRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/asistencia-admin/$id/horas") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.delete("api/asistencia-admin/$id").aRespuesta()

    override suspend fun enviarCorreos(
        body: EnviarCorreosAsistenciaRequest,
    ): RespuestaApi<ApiResponse<EnviarCorreosResultadoDto>> =
        cliente.post("api/asistencia-admin/enviar-correos") {
            cuerpo(body)
        }.aRespuesta()

    override suspend fun getEstadosValidos(): RespuestaApi<ApiResponse<List<EstadoAsistenciaDto>>> =
        cliente.get("api/consultaasistencia/estados-validos").aRespuesta()

    override suspend fun sincronizarCrossChex(
        fecha: String,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/asistencia-admin/sync") {
            parameter("fecha", fecha)
        }.aRespuesta()

    override suspend fun getSyncStatus(
        jobId: String,
    ): RespuestaApi<ApiResponse<CrossChexSyncStatusDto>> =
        cliente.get("api/asistencia-admin/sync/${jobId.encodeURLPathPart()}/status").aRespuesta()

    override suspend fun getSyncActivo(): RespuestaApi<ApiResponse<CrossChexSyncStatusDto>> =
        cliente.get("api/asistencia-admin/sync/active").aRespuesta()

    override suspend fun getTendencia(
        rango: String,
        fecha: String,
        sedeId: Int?,
    ): RespuestaApi<ApiResponse<TendenciaAsistenciaDto>> =
        cliente.get("api/ReportesAsistencia/tendencia") {
            parameter("rango", rango)
            parameter("fecha", fecha)
            parameter("sedeId", sedeId)
        }.aRespuesta()
}
