package com.aulafelis.app.core

/**
 * Compara dos versiones semánticas por componentes numéricos.
 *
 * Devuelve `< 0` si [actual] es anterior a [minima], `0` si son equivalentes y `> 0` si es
 * posterior. Las versiones de distinta longitud se comparan rellenando con ceros, así que
 * `"2.22"` y `"2.22.0"` son equivalentes.
 *
 * Tolera texto pegado a un número porque `InfoApp.version` incluye el `versionCode` entre
 * paréntesis (`"2.22.0 (35)"`): de cada componente se toman solo los dígitos iniciales.
 */
fun compararVersiones(actual: String, minima: String): Int {
    val a = componentes(actual)
    val m = componentes(minima)
    for (i in 0 until maxOf(a.size, m.size)) {
        val ca = a.getOrElse(i) { 0 }
        val cm = m.getOrElse(i) { 0 }
        if (ca != cm) return ca.compareTo(cm)
    }
    return 0
}

private fun componentes(version: String): List<Int> =
    version.split(".").mapNotNull { parte ->
        parte.trim().takeWhile { it.isDigit() }.toIntOrNull()
    }
