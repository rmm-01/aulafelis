package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ProfesorSalonApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.salones.ActualizarProfesorSalonRequest
import com.aulafelis.app.data.network.dto.salones.AsignarProfesorSalonRequest
import com.aulafelis.app.data.network.dto.salones.ProfesorSalonDetalleDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import com.aulafelis.app.data.network.ktor.cuerpo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import kotlinx.serialization.json.JsonElement

/** Implementación Ktor de [ProfesorSalonApi]. Rutas verificadas por `ContratoKtorTest`. */
class ProfesorSalonApiKtor(
    private val cliente: HttpClient,
) : ProfesorSalonApi {

    override suspend fun getAsignaciones(
        profesorId: Int,
    ): RespuestaApi<ApiResponse<List<ProfesorSalonDetalleDto>>> =
        cliente.get("api/ProfesorSalon/profesor/$profesorId").aRespuesta()

    override suspend fun asignar(
        request: AsignarProfesorSalonRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.post("api/ProfesorSalon") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun actualizar(
        profesorId: Int,
        request: ActualizarProfesorSalonRequest,
    ): RespuestaApi<ApiResponse<JsonElement>> =
        cliente.put("api/ProfesorSalon/profesor/$profesorId") {
            cuerpo(request)
        }.aRespuesta()

    override suspend fun eliminar(
        profesorId: Int,
    ): RespuestaApi<ApiResponse<Unit>> =
        cliente.delete("api/ProfesorSalon/profesor/$profesorId").aRespuesta()
}
