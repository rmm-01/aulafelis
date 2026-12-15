package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.profesor.ProfesorEstadisticasDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorEstudianteDetalleDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorMisSalonesConEstudiantesDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorSalonConEstudiantesDto

interface ProfesorApi {

    suspend fun getEstadisticas(): RespuestaApi<ApiResponse<ProfesorEstadisticasDto>>

    suspend fun getMisEstudiantes(): RespuestaApi<ApiResponse<ProfesorMisSalonesConEstudiantesDto>>

    suspend fun getEstudiante(
        id: Int,
    ): RespuestaApi<ApiResponse<ProfesorEstudianteDetalleDto>>

    suspend fun getEstudiantesSalon(
        salonId: Int,
    ): RespuestaApi<ApiResponse<ProfesorSalonConEstudiantesDto>>
}
