package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.EventosCalendarioApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.sistema.ActualizarEventoRequest
import com.aulafelis.app.data.network.dto.sistema.CrearEventoRequest
import com.aulafelis.app.data.network.dto.sistema.EventoCalendarioDto
import com.aulafelis.app.data.network.dto.sistema.EventoCalendarioListaDto
import com.aulafelis.app.data.network.dto.sistema.EventosEstadisticasDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [EventosCalendarioApi]. Rutas verificadas por `ContratoKtorTest`. */
class EventosCalendarioApiKtor(
    private val cliente: HttpClient,
) : EventosCalendarioApi {

    override suspend fun getEventosActivos(
        anio: Int,
    ): RespuestaApi<ApiResponse<List<EventoCalendarioDto>>> =
        cliente.get("api/sistema/eventoscalendario/activos") {
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun listar(
        anio: Int?,
        search: String?,
        tipo: String?,
        estado: Boolean?,
    ): RespuestaApi<ApiResponse<List<EventoCalendarioListaDto>>> =
        cliente.get("api/sistema/eventoscalendario/admin/listar") {
            parameter("anio", anio)
            parameter("search", search)
            parameter("tipo", tipo)
            parameter("estado", estado)
        }.aRespuesta()

    override suspend fun getEstadisticas(
        anio: Int,
    ): RespuestaApi<ApiResponse<EventosEstadisticasDto>> =
        cliente.get("api/sistema/eventoscalendario/admin/estadisticas") {
            parameter("anio", anio)
        }.aRespuesta()

    override suspend fun getDetalle(
        id: Int,
    ): RespuestaApi<ApiResponse<EventoCalendarioListaDto>> =
        cliente.get("api/sistema/eventoscalendario/admin/$id").aRespuesta()

    override suspend fun crear(
        request: CrearEventoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/sistema/eventoscalendario/admin/crear") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizar(
        id: Int,
        request: ActualizarEventoRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/sistema/eventoscalendario/admin/$id/actualizar") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/sistema/eventoscalendario/admin/$id/eliminar").aRespuesta()

    override suspend fun toggleEstado(
        id: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.patch("api/sistema/eventoscalendario/admin/$id/toggle").aRespuesta()
}
