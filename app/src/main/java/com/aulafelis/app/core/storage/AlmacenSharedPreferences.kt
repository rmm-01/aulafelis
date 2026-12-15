package com.aulafelis.app.core.storage

import android.content.Context
import android.content.SharedPreferences

/**
 * [AlmacenClaveValor] sobre `SharedPreferences`.
 *
 * Se usa `commit()` y no `apply()`: `apply()` escribe en un hilo de fondo, y el token debe estar en
 * disco antes de que la llamada retorne — quien acaba de renovarlo desde el `Authenticator` de
 * OkHttp reintenta la petición inmediatamente después.
 *
 * [prefsAEliminar] recibe los nombres de almacenes de versiones anteriores que deben desaparecer.
 * Es específico de Android (`deleteSharedPreferences` no existe en otras plataformas) y por eso
 * queda aquí y no en la clase de sesión.
 */
class AlmacenSharedPreferences(
    context: Context,
    nombre: String,
    prefsAEliminar: List<String> = emptyList(),
) : AlmacenClaveValor {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(nombre, Context.MODE_PRIVATE)

    init {
        prefsAEliminar.forEach { viejo ->
            try {
                context.deleteSharedPreferences(viejo)
            } catch (_: Exception) {
                // Borrar un almacén que ya no existe no es un fallo: es el caso normal en
                // instalaciones nuevas y en las que ya arrancaron una vez con esta versión.
            }
        }
    }

    override fun leerString(clave: String): String? = prefs.getString(clave, null)

    override fun leerInt(clave: String, porDefecto: Int): Int = prefs.getInt(clave, porDefecto)

    override fun leerLong(clave: String, porDefecto: Long): Long = prefs.getLong(clave, porDefecto)

    override fun editar(bloque: EditorAlmacen.() -> Unit) {
        val editor = prefs.edit()
        object : EditorAlmacen {
            override fun putString(clave: String, valor: String) { editor.putString(clave, valor) }
            override fun putInt(clave: String, valor: Int) { editor.putInt(clave, valor) }
            override fun putLong(clave: String, valor: Long) { editor.putLong(clave, valor) }
        }.bloque()
        editor.commit()
    }

    override fun limpiar() {
        prefs.edit().clear().commit()
    }
}
