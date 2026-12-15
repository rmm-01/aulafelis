package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.videoconferencia.VideoTokenDto

interface VideoconferenciaApi {

    suspend fun getToken(
        roomName: String,
    ): RespuestaApi<VideoTokenDto>

    /** Excepción auditada del rol con capacidad de moderar para obtener token fuera de la
     * ventana horaria o con la sala deshabilitada — el backend exige [motivo] y rechaza si el
     * usuario no puede moderar. */
    suspend fun getTokenConExcepcion(
        roomName: String,
        motivo: String,
    ): RespuestaApi<VideoTokenDto>

    /** Habilita/deshabilita la sala de un horario. Solo el rol con capacidad de moderar puede
     * llamarlo — el backend re-valida. Fuera del horario de clase exige [motivo]; [desde]/[hasta]
     * (hora de Perú sin offset) fijan un intervalo de apertura y van juntos. */
    suspend fun setHabilitacion(
        horarioId: Int,
        habilitada: Boolean,
        desde: String? = null,
        hasta: String? = null,
        motivo: String? = null,
    ): RespuestaApi<ApiResponse<Boolean>>

    /** Latido del moderador dentro de la sala. Mientras llegue (TTL de 2 min en el backend), los
     * estudiantes pueden entrar a una sala habilitada fuera de horario. */
    suspend fun registrarPresencia(
        horarioId: Int,
    ): RespuestaApi<ApiResponse<Boolean>>
}
