package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.aprobacion.AprobacionEstudianteListDto
import com.aulanova.app.data.network.dto.aprobacion.AprobacionMasivaRequest
import com.aulanova.app.data.network.dto.aprobacion.BatchCommandResultDto
import com.aulanova.app.data.network.dto.aprobacion.AprobarEstudianteRequest
import com.aulanova.app.data.network.dto.aprobacion.SalonAprobacionListDto
import com.aulanova.app.data.network.dto.common.ApiResponse

interface AprobacionApi {

    /** [anio] 0 = año actual (lo resuelve el backend en hora de Perú). */
    suspend fun getSalonesProfesor(anio: Int): RespuestaApi<ApiResponse<List<SalonAprobacionListDto>>>

    suspend fun getSalonesAdmin(anio: Int): RespuestaApi<ApiResponse<List<SalonAprobacionListDto>>>

    /**
     * [periodoId] es obligatorio en la práctica: sin él el backend no encuentra las aprobaciones
     * ya registradas y devuelve a todos como pendientes.
     */
    suspend fun getEstudiantesSalon(
        salonId: Int,
        periodoId: Int,
    ): RespuestaApi<ApiResponse<List<AprobacionEstudianteListDto>>>

    suspend fun aprobarEstudiante(
        request: AprobarEstudianteRequest,
    ): RespuestaApi<ApiResponse<Unit>>

    suspend fun aprobarMasivo(
        body: AprobacionMasivaRequest,
    ): RespuestaApi<ApiResponse<BatchCommandResultDto>>
}
