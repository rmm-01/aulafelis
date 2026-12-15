package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.salones.AccionEstudianteSalonResponse
import com.aulafelis.app.data.network.dto.salones.ActualizarSalonRequest
import com.aulafelis.app.data.network.dto.salones.CrearSalonRequest
import com.aulafelis.app.data.network.dto.salones.EstudianteDisponibleDto
import com.aulafelis.app.data.network.dto.salones.GradoConSeccionesDto
import com.aulafelis.app.data.network.dto.salones.RetirarEstudianteRequest
import com.aulafelis.app.data.network.dto.salones.SalonEstudianteListDto
import com.aulafelis.app.data.network.dto.salones.SalonListDto
import com.aulafelis.app.data.network.dto.salones.TransferirEstudianteRequest
import kotlinx.serialization.json.JsonElement

interface SalonesApi {

    suspend fun listar(): RespuestaApi<ApiResponse<List<SalonListDto>>>

    suspend fun getDetalle(
        id: Int,
    ): RespuestaApi<ApiResponse<SalonListDto>>

    suspend fun getGrados(): RespuestaApi<ApiResponse<List<GradoConSeccionesDto>>>

    suspend fun crear(
        body: CrearSalonRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun actualizar(
        id: Int,
        body: ActualizarSalonRequest,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun eliminar(
        id: Int,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun listarEstudiantes(
        salonId: Int,
    ): RespuestaApi<ApiResponse<List<SalonEstudianteListDto>>>

    suspend fun buscarEstudiantesSinSalon(
        query: String = "",
    ): RespuestaApi<ApiResponse<List<EstudianteDisponibleDto>>>

    suspend fun agregarEstudiante(
        salonId: Int,
        estudianteId: Int,
    ): RespuestaApi<ApiResponse<JsonElement>>

    suspend fun transferirEstudiante(
        salonId: Int,
        estudianteId: Int,
        body: TransferirEstudianteRequest,
    ): RespuestaApi<ApiResponse<AccionEstudianteSalonResponse>>

    suspend fun retirarEstudiante(
        salonId: Int,
        estudianteId: Int,
        body: RetirarEstudianteRequest,
    ): RespuestaApi<ApiResponse<AccionEstudianteSalonResponse>>
}
