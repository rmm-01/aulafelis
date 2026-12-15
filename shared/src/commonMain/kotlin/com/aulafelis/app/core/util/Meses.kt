package com.aulafelis.app.core.util

/**
 * Los nombres de los meses, en español.
 *
 * Reemplaza a `Month.getDisplayName(TextStyle.FULL, Locale("es"))`, que es `java.time` y no
 * existe en Kotlin/Native. La lista ya estaba escrita a mano en `AsistenciaScreen`; aquí solo
 * pasa a ser la única copia.
 *
 * Escribirlos en vez de pedírselos a la plataforma no es una pérdida: la app es monolingüe y
 * `getDisplayName` dependía del `Locale`, así que en un dispositivo configurado en inglés el
 * selector de meses salía en inglés dentro de una interfaz en español.
 */
val MESES_ES = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

/** [mes] va de 1 a 12, como `LocalDate.month` de kotlinx-datetime. */
fun nombreMes(mes: Int): String = MESES_ES.getOrElse(mes - 1) { "" }
