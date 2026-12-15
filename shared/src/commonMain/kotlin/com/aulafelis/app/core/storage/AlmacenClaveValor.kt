package com.aulafelis.app.core.storage

/**
 * Almacén clave-valor síncrono y pequeño, para los datos de sesión.
 *
 * Es la única parte de [com.aulafelis.app.core.session.TokenStorage] y de
 * [com.aulafelis.app.core.session.PermisosStorage] que depende de la plataforma:
 * `SharedPreferences` en Android, `NSUserDefaults`/Keychain en iOS. La lógica de encima —márgenes
 * de expiración, TTL de la caché, parseo del JWT— no depende de dónde se guarden los bytes, así que
 * vive entera en `commonMain`.
 *
 * Se abstrae la *forma* (leer y escribir claves) en vez de declarar las dos clases `expect`: con
 * `expect/actual` habría que reescribir esa lógica en cada plataforma y mantenerlas en paralelo.
 *
 * **Síncrono a propósito.** `TokenStorage.getTokenSync` lo llama `defaultRequest` del cliente Ktor,
 * que no puede suspender ahí. Tanto `SharedPreferences` como `NSUserDefaults` leen de memoria, así
 * que no es una llamada cara — es DataStore, con su API de `Flow`, el que no encaja aquí.
 */
interface AlmacenClaveValor {

    fun leerString(clave: String): String?

    fun leerInt(clave: String, porDefecto: Int): Int

    fun leerLong(clave: String, porDefecto: Long): Long

    /**
     * Aplica todas las escrituras de [bloque] como una sola operación, y no devuelve el control
     * hasta que están en disco.
     *
     * La atomicidad importa: `saveUserInfo` escribe cinco claves que describen a *un* usuario. Si se
     * guardaran de a una y el proceso muriera a la mitad, la siguiente sesión arrancaría con el rol
     * de un usuario y el DNI de otro.
     */
    fun editar(bloque: EditorAlmacen.() -> Unit)

    fun limpiar()
}

/** Acumulador de escrituras que recibe el bloque de [AlmacenClaveValor.editar]. */
interface EditorAlmacen {
    fun putString(clave: String, valor: String)
    fun putInt(clave: String, valor: Int)
    fun putLong(clave: String, valor: Long)
}
