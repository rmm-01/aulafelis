package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse

interface ExplicacionesApi {

    /**
     * Resuelve el texto (default + override por rol, ya calculado por el backend) de las
     * anclas presentes en la vista actual. Una ancla sin fila cargada simplemente no aparece
     * en la respuesta — el caller decide el mensaje genérico de fallback.
     */
    suspend fun resolver(anclas: List<String>): RespuestaApi<ApiResponse<Map<String, String>>>
}
