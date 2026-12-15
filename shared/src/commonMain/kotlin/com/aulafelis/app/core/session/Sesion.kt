package com.aulafelis.app.core.session

/**
 * Los cinco datos de identidad que la UI necesita saber del usuario logueado.
 *
 * Existe para romper el acoplamiento de los ViewModels con `TokenStorage`, que es de Android
 * (`EncryptedSharedPreferences`) y no puede vivir en `commonMain`. Los ViewModels nunca necesitaron
 * la clase entera —guardar el token, medir su expiración, limpiarlo— sino solo estos getters: de
 * los 37 usos de `TokenStorage` que había en `ui/`, los 37 caen aquí.
 *
 * Es la misma jugada que en `crearAulaFelisHttpClient`, donde `TokenStorage` se sustituyó por
 * `() -> String?`: depender de la forma del dato y no del tipo que lo guarda. Con cinco métodos
 * una interfaz se lee mejor que cinco lambdas sueltas.
 *
 * En iOS la implementará lo que envuelva al Keychain; en los tests, un `mockk<Sesion>()` sin
 * necesidad de contexto Android.
 */
interface Sesion {
    fun getRol(): String?
    fun getNombre(): String?
    fun getDni(): String?
    fun getEntityId(): Int
    fun getSedeId(): Int
}
