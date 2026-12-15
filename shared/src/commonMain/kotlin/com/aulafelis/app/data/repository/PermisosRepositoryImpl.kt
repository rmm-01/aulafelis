package com.aulafelis.app.data.repository

import com.aulafelis.app.core.accesos.AccesosRapidos
import com.aulafelis.app.core.session.PermisosStorage
import com.aulafelis.app.data.network.api.AuthApi
import com.aulafelis.app.domain.repository.PermisosRepository
import com.aulafelis.app.data.network.extensions.errorMessage

class PermisosRepositoryImpl(
    private val authApi: AuthApi,
    private val permisosStorage: PermisosStorage,
    private val accesosRapidos: AccesosRapidos
) : PermisosRepository {

    override suspend fun cargarYCachear(): Result<List<String>> {
        return try {
            val response = authApi.getCapabilities()
            if (response.isSuccessful) {
                val capabilities = response.body()?.data?.map { it.codigo } ?: emptyList()
                permisosStorage.saveCapabilities(capabilities)
                Result.success(capabilities)
            } else {
                Result.failure(Exception(response.errorMessage()))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Sin fail-open: antes, una lista vacía respondía `true` a todo. Eso hacía que un fallo
    // al cargar las capabilities se viera como "permiso total" y la app abriera pantallas
    // que el backend rechaza con 403. Quién no tiene capabilities cargadas se decide arriba
    // (ver `hayCapabilitiesCargadas`), no aquí.
    override fun tieneCapability(code: String): Boolean =
        permisosStorage.getCapabilities().any { it.equals(code, ignoreCase = true) }

    override fun getCapabilities(): List<String> = permisosStorage.getCapabilities()

    override fun hayCapabilitiesCargadas(): Boolean = permisosStorage.hayCache()

    override fun necesitaRecargar(): Boolean = permisosStorage.isExpired()

    /** Los accesos rápidos salen de las capabilities: se van con ellas (logout, Settings y expiración). */
    override fun limpiar() {
        permisosStorage.clear()
        accesosRapidos.limpiar()
    }
}
