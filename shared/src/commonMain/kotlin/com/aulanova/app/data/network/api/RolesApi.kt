package com.aulanova.app.data.network.api

import com.aulanova.app.data.network.RespuestaApi
import com.aulanova.app.data.network.dto.common.ApiResponse
import com.aulanova.app.data.network.dto.roles.RolDto

interface RolesApi {

    suspend fun getRoles(): RespuestaApi<ApiResponse<List<RolDto>>>
}
