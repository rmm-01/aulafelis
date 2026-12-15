package com.aulafelis.app.core.util

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * `Double` con [decimales] cifras, siempre las mismas. Reemplaza a `"%.1f".format(x)`.
 *
 * `String.format` es de la JVM y no existe en `commonMain`; kotlinx no trae un `printf`. La
 * cuenta se hace a mano: escalar, redondear y volver a partir.
 *
 * Diferencia a tener presente: `%.1f` de Java redondea los empates alejándose del cero (`-2.5`
 * → `-3`), y [roundToLong] los redondea hacia +∞ (`-2.5` → `-2`). Solo diverge en negativos
 * exactamente a mitad de camino, y los cuatro sitios que usan esto muestran porcentajes y
 * promedios que no son negativos.
 */
fun Double.aDecimales(decimales: Int): String {
    if (decimales <= 0) return roundToLong().toString()

    var factor = 1L
    repeat(decimales) { factor *= 10 }

    val escalado = (this * factor).roundToLong()
    val entero = escalado / factor
    val resto = abs(escalado % factor).toString().padStart(decimales, '0')
    // Con `entero == 0` el signo se pierde en la división: -0.4 daría "0.4" sin esto.
    val signo = if (escalado < 0 && entero == 0L) "-" else ""
    return "$signo$entero.$resto"
}

/** Como [aDecimales] pero con `+` explícito en los positivos, igual que `%+.1f`. */
fun Double.aDecimalesConSigno(decimales: Int): String =
    if (this >= 0) "+${aDecimales(decimales)}" else aDecimales(decimales)
