package com.aulafelis.app.data.network.ktor.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ProfesorApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.profesor.ProfesorEstadisticasDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorEstudianteDetalleDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorMisSalonesConEstudiantesDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorSalonConEstudiantesDto
import com.aulafelis.app.data.network.ktor.aRespuesta
import io.ktor.client.HttpClient
import io.ktor.client.request.get

/** Implementación Ktor de [ProfesorApi]. Rutas verificadas por `ContratoKtorTest`. */
class ProfesorApiKtor(
    private val cliente: HttpClient,
) : ProfesorApi {

    override suspend fun getEstadisticas(): RespuestaApi<ApiResponse<ProfesorEstadisticasDto>> =
        cliente.get("api/profesor/estadisticas").aRespuesta()

    override suspend fun getMisEstudiantes(): RespuestaApi<ApiResponse<ProfesorMisSalonesConEstudiantesDto>> =
        cliente.get("api/profesor/mis-estudiantes").aRespuesta()

    override suspend fun getEstudiante(
        id: Int,
    ): RespuestaApi<ApiResponse<ProfesorEstudianteDetalleDto>> =
        cliente.get("api/profesor/estudiante/$id").aRespuesta()

    override suspend fun getEstudiantesSalon(
        salonId: Int,
    ): RespuestaApi<ApiResponse<ProfesorSalonConEstudiantesDto>> =
        cliente.get("api/profesor/estudiantes-salon/$salonId").aRespuesta()
}
