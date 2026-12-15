package com.aulafelis.app.core.util

/**
 * Devuelve el texto solo si tiene contenido; `null` si era nulo o solo espacios.
 *
 * Nació al mover los DTOs a `:shared` (fase 3 KMP). El patrón de antes —
 * `if (!dto.correo.isNullOrBlank()) Text(dto.correo)`— dejó de compilar en 20 sitios: Kotlin
 * solo hace smart cast sobre valores **estables**, y una propiedad de otro módulo no lo es,
 * porque ese módulo podría recompilarse con un getter que devuelva algo distinto en cada
 * llamada. Dentro del mismo módulo el compilador lo ve todo y puede garantizarlo.
 *
 * `dto.correo.siTieneTexto()?.let { Text(it) }` no depende de esa garantía: lee la propiedad
 * una sola vez y trabaja sobre esa copia.
 */
fun String?.siTieneTexto(): String? = this?.takeIf { it.isNotBlank() }
