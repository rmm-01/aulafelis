package com.aulafelis.app.core.util

import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn

/**
 * Los tres formatos de fecha del proyecto, sobre `kotlinx-datetime`.
 *
 * `java.time` no existe en Kotlin/Native, y era el último acoplamiento de 14 ViewModels con la
 * JVM. La traducción es casi literal salvo en dos puntos:
 *
 * - **`API_DATE` ya no es un objeto formateador.** El `toString()` de `LocalDate` en
 *   kotlinx-datetime ya es ISO-8601, así que donde había `fecha.format(API_DATE)` ahora basta
 *   `fecha.toString()`. Se deja [API_DATE] porque `LocalDate.parse` de un texto del backend sigue
 *   necesitando decir explícitamente qué forma espera.
 * - **`API_DATETIME` sí hace falta declararlo.** El `toString()` de `LocalDateTime` omite los
 *   segundos cuando son cero (`2024-01-15T08:30`), y el backend espera los seis campos siempre.
 */
object DateFormatters {
    val API_DATE = LocalDate.Formats.ISO

    val API_DATETIME = LocalDateTime.Format {
        date(LocalDate.Formats.ISO)
        char('T')
        hour(); char(':'); minute(); char(':'); second()
    }

    val DISPLAY_DATE = LocalDate.Format {
        day(); char('/'); monthNumber(); char('/'); year()
    }

    /**
     * `yyyyMMdd_HHmmss`, para nombres de archivo. Reemplaza al `SimpleDateFormat` que armaba el
     * nombre de la foto en Permisos de Salud. Se deja fijo, sin `Locale`: el original usaba
     * `Locale.getDefault()`, lo que en un dispositivo con calendario no gregoriano podía producir
     * un nombre con otro año.
     */
    val SELLO_ARCHIVO = LocalDateTime.Format {
        year(); monthNumber(); day(); char('_'); hour(); minute(); second()
    }

    fun selloArchivo(): String =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).format(SELLO_ARCHIVO)

    /** Hoy según el reloj y la zona del dispositivo, en ISO — lo que espera la API. */
    fun hoy(): String = hoyLocal().toString()

    fun hoyLocal(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

    fun ahoraDateTime(): String =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).format(API_DATETIME)

    /** ISO → `dd/MM/yyyy`. Tolera que le llegue un datetime completo y devuelve la entrada si no parsea. */
    fun aDisplay(fechaIso: String): String = try {
        LocalDate.parse(fechaIso.substringBefore("T")).format(DISPLAY_DATE)
    } catch (_: Exception) {
        fechaIso
    }
}
