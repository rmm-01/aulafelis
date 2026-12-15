package com.aulafelis.app.domain.repository

import com.aulafelis.app.data.network.dto.roles.RolDto

interface RolRepository {
    suspend fun cargarRoles(): List<RolDto>
    fun getRolesCached(): List<RolDto>
    fun limpiar()
}
