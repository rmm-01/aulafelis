package com.aulafelis.app.data.network.api

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.roles.RolDto

interface RolesApi {

    suspend fun getRoles(): RespuestaApi<ApiResponse<List<RolDto>>>
}
