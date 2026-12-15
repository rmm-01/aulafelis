package com.aulafelis.app.core.session

/**
 * Implementación Android de [SesionEfectiva]: combina [TokenStorage] (identidad real del JWT)
 * con [ViewAsSessionHolder] (identidad suplantada, si hay una activa).
 */
class SesionEfectivaImpl(
    private val tokenStorage: TokenStorage,
    private val viewAsSessionHolder: ViewAsSessionHolder
) : SesionEfectiva {

    override fun rol(): String? = viewAsSessionHolder.activaSync()?.rol ?: tokenStorage.getRol()

    override fun entityId(): Int =
        viewAsSessionHolder.activaSync()?.entityId ?: tokenStorage.getEntityId()
}
