package com.aulafelis.app.ui.home

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.domain.repository.PermisosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * El menú visible como flujo, para quien vive fuera de Inicio (la barra inferior, en `App`).
 *
 * No guarda estado propio: [refrescar] siempre recalcula desde la caché de capabilities y la
 * sesión, así que tras un logout no puede quedar el menú del usuario anterior. Lo llaman Inicio
 * cuando terminan de bajar las capabilities, y `App` al cambiar de pantalla.
 */
class MenuDelUsuario(
    private val permisosRepository: PermisosRepository,
    private val sesion: Sesion
) {
    private val _items = MutableStateFlow<List<MenuItem>>(emptyList())
    val items: StateFlow<List<MenuItem>> = _items.asStateFlow()

    fun refrescar() {
        _items.value = if (permisosRepository.hayCapabilitiesCargadas()) {
            menuVisible(sesion.getRol() ?: "", permisosRepository::tieneCapability)
        } else emptyList()
    }
}
