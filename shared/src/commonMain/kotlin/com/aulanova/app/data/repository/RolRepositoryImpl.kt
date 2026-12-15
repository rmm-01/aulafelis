package com.aulanova.app.data.repository

import kotlin.concurrent.Volatile
import com.aulanova.app.core.logging.Log
import com.aulanova.app.data.network.api.RolesApi
import com.aulanova.app.data.network.dto.roles.RolDto
import com.aulanova.app.domain.model.Rol
import com.aulanova.app.domain.repository.RolRepository

class RolRepositoryImpl(
    private val rolesApi: RolesApi
) : RolRepository {

    @Volatile
    private var cache: List<RolDto>? = null

    override suspend fun cargarRoles(): List<RolDto> {
        cache?.let { return it }
        return try {
            val resp = rolesApi.getRoles()
            val roles = if (resp.isSuccessful) resp.body()?.data else null
            if (!roles.isNullOrEmpty()) {
                val ordenados = roles.sortedBy { it.orden }
                cache = ordenados
                ordenados
            } else {
                fallback()
            }
        } catch (e: Exception) {
            Log.w("RolRepository", "Error cargando roles del backend, usando fallback", e)
            fallback()
        }
    }

    override fun getRolesCached(): List<RolDto> = cache ?: fallback()

    override fun limpiar() { cache = null }

    private fun fallback(): List<RolDto> = Rol.TODOS.mapIndexed { idx, nombre ->
        RolDto(
            id = idx + 1,
            codigo = codigoFallback(nombre),
            nombre = Rol.displayName(nombre),
            esStaff = nombre in Rol.ADMINISTRATIVOS,
            esPasivo = nombre == Rol.DIRECTOR || nombre == Rol.ADMINISTRADOR,
            requiereSalon = nombre == Rol.ESTUDIANTE,
            orden = idx + 1
        )
    }

    private fun codigoFallback(nombre: String): String = when (nombre) {
        Rol.ESTUDIANTE -> "E"
        Rol.PROFESOR -> "P"
        Rol.ASISTENTE_ADMINISTRATIVO -> "A"
        Rol.COORDINADOR_ACADEMICO -> "C"
        Rol.PROMOTOR -> "M"
        Rol.DIRECTOR -> "D"
        Rol.APODERADO -> "O"
        Rol.ADMINISTRADOR -> "N"
        else -> "?"
    }
}
