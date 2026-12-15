package com.aulafelis.app.ui.navegacion

import com.aulafelis.app.core.navigation.NavRoutes
import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.ui.home.IconoMenu
import com.aulafelis.app.ui.home.MenuItem

/**
 * Una pestaña de la barra inferior.
 *
 * @param destino la ruta a la que se navega al tocarla.
 * @param patron la `route` del destino en el grafo, que no siempre coincide con [destino]:
 *   Mensajería lleva un argumento opcional, así que su patrón es `mensajeria?profesorNombre={…}`.
 *   Sirve para saber qué pestaña está activa mirando la pila.
 * @param icono `null` en Inicio y Más, que no salen del menú y dibujan su propio vector.
 */
data class PestanaInferior(
    val titulo: String,
    val destino: String,
    val patron: String,
    val icono: IconoMenu? = null
)

val PESTANA_INICIO = PestanaInferior("Inicio", NavRoutes.HOME, NavRoutes.HOME)
val PESTANA_MAS = PestanaInferior("Más", NavRoutes.MAS, NavRoutes.MAS)

/** Ruta del menú → cómo se llama y adónde va como pestaña. El orden de la lista es el de la barra. */
private class Candidata(val rutaMenu: String, val titulo: String, val destino: String, val patron: String = destino)

private val HORARIO = Candidata("horario", "Horario", NavRoutes.HORARIO)
private val MENSAJES = Candidata("mensajeria", "Mensajes", NavRoutes.mensajeria(), NavRoutes.MENSAJERIA)
private val NOTAS = Candidata("calificaciones", "Notas", NavRoutes.CALIFICACIONES)

private fun candidatasPara(rol: String): List<Candidata> = when (rol) {
    Rol.PROFESOR -> listOf(HORARIO, Candidata("asistencia_curso", "Asistencia", NavRoutes.ASISTENCIA_CURSO), MENSAJES)
    Rol.ESTUDIANTE -> listOf(HORARIO, NOTAS, MENSAJES)
    Rol.APODERADO -> listOf(Candidata("asistencia", "Asistencia", NavRoutes.ASISTENCIA), NOTAS)
    else -> listOf(
        Candidata("asistencia_director", "Asistencias", NavRoutes.ASISTENCIA_DIRECTOR),
        Candidata("horario", "Horarios", NavRoutes.HORARIO),
        Candidata("notificaciones_admin", "Avisos", NavRoutes.NOTIFICACIONES_ADMIN)
    )
}

/**
 * Inicio, luego las del rol que el usuario puede abrir y por último Más. [menu] es el menú ya
 * filtrado por capabilities: sin el permiso, la pestaña no aparece (y tampoco estaría en Más).
 */
fun pestanasPara(rol: String, menu: List<MenuItem>): List<PestanaInferior> {
    val delRol = candidatasPara(rol).mapNotNull { c ->
        menu.firstOrNull { it.ruta == c.rutaMenu }?.let { PestanaInferior(c.titulo, c.destino, c.patron, it.icono) }
    }
    return listOf(PESTANA_INICIO) + delRol + PESTANA_MAS
}

/**
 * La pestaña activa es la de la raíz más reciente en la pila, así sigue marcada mientras se navega
 * dentro de ella (un curso abierto desde Horario sigue en "Horario"). Si no hay ninguna, Inicio.
 */
fun pestanaActiva(pestanas: List<PestanaInferior>, rutasEnPila: List<String?>): PestanaInferior =
    rutasEnPila.asReversed().firstNotNullOfOrNull { ruta -> pestanas.firstOrNull { it.patron == ruta && it != PESTANA_INICIO } }
        ?: PESTANA_INICIO

/** Pantallas sin sesión: ahí la barra no tiene sentido. */
val RUTAS_SIN_BARRA = setOf(NavRoutes.ONBOARDING, NavRoutes.LOGIN, NavRoutes.RECUPERAR_CONTRASENA)
