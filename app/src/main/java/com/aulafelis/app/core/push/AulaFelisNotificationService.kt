package com.aulafelis.app.core.push

/**
 * Constantes compartidas para deep links de notificaciones locales.
 * El push remoto se retiró de la versión de portafolio; puede conectarse a un proveedor propio
 * sin cambiar el contrato de navegación.
 */
object AulaFelisNotificationService {
    const val EXTRA_DEEP_LINK_ROUTE = "deep_link_route"
    const val EXTRA_DEEP_LINK_TARGET_ID = "deep_link_target_id"
}
