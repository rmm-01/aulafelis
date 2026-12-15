package com.aulanova.app.domain.repository

import com.aulanova.app.data.network.dto.roles.RolDto

interface RolRepository {
    suspend fun cargarRoles(): List<RolDto>
    fun getRolesCached(): List<RolDto>
    fun limpiar()
}
