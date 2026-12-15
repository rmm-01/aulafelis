package com.aulafelis.app.core.storage

/**
 * Andamiaje de la fase 6 — **provisional, no es la implementación final**.
 *
 * Guarda en un mapa en memoria, así que la sesión muere con el proceso: al relanzar la app hay que
 * volver a iniciar sesión. Existe para que el primer arranque en el simulador funcione de punta a
 * punta antes de tocar nada de Apple, y para que se vea qué falla de verdad (la red, el grafo de
 * Koin) sin que el almacenamiento estorbe.
 *
 * **Lo que va aquí en la implementación real**: `NSUserDefaults` para todo salvo el token, y
 * Keychain Services para el token. Es el equivalente de la decisión pendiente de INV-AUTH01 en
 * Android — con la diferencia de que en iOS el Keychain no tiene el historial de
 * `AEADBadTagException` que hizo abandonar `EncryptedSharedPreferences`.
 *
 * Dos trampas de `NSUserDefaults` al escribirlo:
 *
 * 1. **`integerForKey` devuelve `0` cuando la clave no existe**, no null. Para respetar el
 *    `porDefecto` de [leerInt] y [leerLong] hay que preguntar antes por `objectForKey`.
 * 2. **No hay transacción.** [editar] promete atomicidad y `NSUserDefaults` escribe clave a clave;
 *    la forma de cumplirlo es acumular en un mapa y volcarlo de una, que es justo lo que hace
 *    [EditorAlmacen]. No basta con llamar a `synchronize()` al final.
 */
class AlmacenEnMemoriaProvisional : AlmacenClaveValor {

    private val datos = mutableMapOf<String, Any>()

    override fun leerString(clave: String): String? = datos[clave] as? String

    override fun leerInt(clave: String, porDefecto: Int): Int = datos[clave] as? Int ?: porDefecto

    override fun leerLong(clave: String, porDefecto: Long): Long = datos[clave] as? Long ?: porDefecto

    override fun editar(bloque: EditorAlmacen.() -> Unit) {
        val pendientes = mutableMapOf<String, Any>()
        object : EditorAlmacen {
            override fun putString(clave: String, valor: String) { pendientes[clave] = valor }
            override fun putInt(clave: String, valor: Int) { pendientes[clave] = valor }
            override fun putLong(clave: String, valor: Long) { pendientes[clave] = valor }
        }.bloque()
        datos.putAll(pendientes)
    }

    override fun limpiar() {
        datos.clear()
    }
}
