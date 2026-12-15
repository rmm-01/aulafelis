package com.aulafelis.app.core.accesos

import com.aulafelis.app.core.navigation.DeepLink
import com.aulafelis.app.ui.home.MenuItem

/**
 * Accesos que aparecen al mantener presionado el ícono de la app. En Android son los dynamic
 * shortcuts; iOS (Home Screen Quick Actions) queda como no-op hasta la fase 6.
 *
 * Al tocar uno, la plataforma abre la app con un [DeepLink] de la misma forma que una notificación push.
 */
interface AccesosRapidos {
    fun publicar(items: List<MenuItem>)
    fun limpiar()
}

class AccesosRapidosNoOp : AccesosRapidos {
    override fun publicar(items: List<MenuItem>) = Unit
    override fun limpiar() = Unit
}

/** Lo que más se abre a diario va primero. El launcher muestra como mucho 4. */
private val PRIORIDAD = listOf(
    "horario", "asistencia_curso", "asistencia_director", "calificaciones",
    "mensajeria", "videoconferencias", "asistencia", "notificaciones"
)
const val MAX_ACCESOS_RAPIDOS = 4

/**
 * Elige los accesos entre los ítems que el menú ya filtró por capabilities (sin permiso no hay
 * acceso) y solo los que [DeepLink] sabe abrir.
 */
fun elegirAccesosRapidos(menu: List<MenuItem>): List<MenuItem> =
    PRIORIDAD.mapNotNull { ruta -> menu.firstOrNull { it.ruta == ruta } }
        .filter { DeepLink(it.ruta, null).resolveNavRoute() != null }
        .take(MAX_ACCESOS_RAPIDOS)
