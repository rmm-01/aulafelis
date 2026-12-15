package com.aulafelis.app.core.session

import com.aulafelis.app.core.storage.AlmacenClaveValor
import kotlin.time.Clock

/**
 * Implementa [Sesion]: los getters de identidad son la parte que la UI comparte con iOS.
 *
 * Recibe el [AlmacenClaveValor] ya construido, así que no sabe si detrás hay `SharedPreferences` o
 * el Keychain. Lo que sí es suyo —y por eso está aquí y no duplicado por plataforma— es el criterio
 * de cuándo se considera caducada una sesión.
 */
class TokenStorage(
    private val almacen: AlmacenClaveValor
) : Sesion {

    suspend fun saveToken(token: String) = saveTokenSync(token)

    suspend fun getToken(): String? = almacen.leerString(KEY_TOKEN)

    suspend fun saveUserInfo(rol: String, nombreCompleto: String, entityId: Int, sedeId: Int, dni: String) {
        almacen.editar {
            putString(KEY_ROL, rol)
            putString(KEY_NOMBRE, nombreCompleto)
            putInt(KEY_ENTITY_ID, entityId)
            putInt(KEY_SEDE_ID, sedeId)
            putString(KEY_DNI, dni)
        }
    }

    override fun getRol(): String? = almacen.leerString(KEY_ROL)
    override fun getNombre(): String? = almacen.leerString(KEY_NOMBRE)
    override fun getDni(): String? = almacen.leerString(KEY_DNI)
    override fun getEntityId(): Int = almacen.leerInt(KEY_ENTITY_ID, -1)
    override fun getSedeId(): Int = almacen.leerInt(KEY_SEDE_ID, -1)
    fun isLoggedIn(): Boolean = getTokenSync() != null && !tokenExpirado()

    /**
     * true si el token ya caducó según la duración con la que fue emitido.
     *
     * Se mide contra el reloj local desde que se guardó el token (no contra el `exp` absoluto)
     * para no romper sesiones válidas en dispositivos con la hora desajustada.
     * Si no se pudo determinar la duración, se asume vigente y el backend decide.
     */
    fun tokenExpirado(margenMs: Long = EXPIRY_MARGIN_MS): Boolean {
        val expiraEn = almacen.leerLong(KEY_TOKEN_EXPIRA_LOCAL, 0L)
        if (expiraEn <= 0L) return false
        return ahoraMs() >= (expiraEn - margenMs)
    }

    /** Milisegundos restantes de sesión, o null si no se conoce la duración del token. */
    fun msRestantesSesion(): Long? {
        val expiraEn = almacen.leerLong(KEY_TOKEN_EXPIRA_LOCAL, 0L)
        if (expiraEn <= 0L) return null
        return (expiraEn - ahoraMs()).coerceAtLeast(0L)
    }

    suspend fun saveRefreshToken(refreshToken: String) = saveRefreshTokenSync(refreshToken)

    fun getRefreshTokenSync(): String? = almacen.leerString(KEY_REFRESH_TOKEN)

    // Sync saves para uso desde Authenticator (hilo IO de OkHttp)
    fun saveTokenSync(token: String) {
        val duracion = JwtUtils.duracionMs(token)
        val expiraLocal = if (duracion != null) ahoraMs() + duracion else 0L
        almacen.editar {
            putString(KEY_TOKEN, token)
            putLong(KEY_TOKEN_EXPIRA_LOCAL, expiraLocal)
        }
    }

    fun saveRefreshTokenSync(refreshToken: String) {
        almacen.editar { putString(KEY_REFRESH_TOKEN, refreshToken) }
    }

    suspend fun clear() = almacen.limpiar()

    private companion object {
        /** Reemplaza a `System.currentTimeMillis()`, que no existe en Kotlin/Native. */
        fun ahoraMs(): Long = Clock.System.now().toEpochMilliseconds()

        /** Se considera expirado 30 s antes para no lanzar requests condenadas a fallar. */
        const val EXPIRY_MARGIN_MS = 30_000L
        const val KEY_TOKEN_EXPIRA_LOCAL = "token_expira_local"
        const val KEY_TOKEN = "token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_ROL = "rol"
        const val KEY_NOMBRE = "nombre_completo"
        const val KEY_ENTITY_ID = "entity_id"
        const val KEY_SEDE_ID = "sede_id"
        const val KEY_DNI = "dni"
    }

    // Alias sin suspend para acceso síncrono desde interceptor
    fun getTokenSync(): String? = almacen.leerString(KEY_TOKEN)
}
