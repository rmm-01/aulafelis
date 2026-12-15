package com.aulafelis.app.domain.repository

interface PermisosRepository {
    suspend fun cargarYCachear(): Result<List<String>>

    /** Verificación exacta e insensible a mayúsculas (INV-PERM02). */
    fun tieneCapability(code: String): Boolean

    fun getCapabilities(): List<String>

    /**
     * True si alguna vez se cachearon capabilities para la sesión actual.
     *
     * Distingue "el backend respondió y el rol no tiene ninguna" (lista vacía legítima)
     * de "todavía no sabemos" (falló la carga). Sin esta distinción no se puede decidir
     * qué mostrar sin arriesgar un menú lleno de pantallas que responderán 403.
     */
    fun hayCapabilitiesCargadas(): Boolean

    fun necesitaRecargar(): Boolean
    fun limpiar()
}
