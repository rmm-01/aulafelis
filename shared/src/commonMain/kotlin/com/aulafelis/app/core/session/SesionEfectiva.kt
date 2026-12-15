package com.aulafelis.app.core.session

/**
 * La identidad con la que se ejecutan las mutaciones: la del usuario "ver como" si un Director
 * está impersonando a otro, o la real del JWT en caso contrario.
 *
 * Solo se inyecta en los ViewModels de las pantallas con mutación habilitada para "ver como"
 * en el backend (Cursos/Contenido, Asistencia de Curso, Calificaciones) — el resto de la app
 * (permisos, sede, `puedeEditar`) lee [Sesion] directamente.
 *
 * Es una interfaz por el mismo motivo que [Sesion]: quien la implementa necesita `TokenStorage`
 * y `ViewAsSessionHolder`, que son de Android. Los ViewModels solo necesitan estos dos datos.
 */
interface SesionEfectiva {

    fun rol(): String?

    fun entityId(): Int
}
