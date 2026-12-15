package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.dto.configuracion.VersionMovilDto

interface ConfiguracionApi {

    /**
     * [plataforma] no tiene valor por defecto a proposito: lo tenia (`"android"`) y era una
     * decision de plataforma escondida en la capa de red. Sale de `InfoApp.plataforma`.
     */
    suspend fun getVersionMovil(
        plataforma: String,
    ): RespuestaApi<ApiResponse<VersionMovilDto>>
}
