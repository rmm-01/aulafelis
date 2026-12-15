package com.aulafelis.app.core.accesos

import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.ui.home.MenuItem
import com.aulafelis.app.ui.home.menuItemsParaRol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccesosRapidosTest {

    @Test
    fun `profesor con todos los permisos recibe los 4 de mas uso en orden de prioridad`() {
        val rutas = elegirAccesosRapidos(menuItemsParaRol(Rol.PROFESOR)).map { it.ruta }
        assertEquals(listOf("horario", "asistencia_curso", "calificaciones", "mensajeria"), rutas)
    }

    @Test
    fun `sin un permiso ese acceso no aparece y entra el siguiente`() {
        val sinMensajeria = menuItemsParaRol(Rol.ESTUDIANTE).filterNot { it.ruta == "mensajeria" }
        val rutas = elegirAccesosRapidos(sinMensajeria).map { it.ruta }
        assertEquals(listOf("horario", "calificaciones", "videoconferencias", "asistencia"), rutas)
    }

    @Test
    fun `nunca pasa de 4 y solo incluye rutas que el deep link sabe abrir`() {
        Rol.TODOS.forEach { rol ->
            val elegidos = elegirAccesosRapidos(menuItemsParaRol(rol))
            assertTrue(rol, elegidos.size <= MAX_ACCESOS_RAPIDOS)
            elegidos.forEach { assertTrue(it.ruta, com.aulafelis.app.core.navigation.DeepLink(it.ruta, null).resolveNavRoute() != null) }
        }
    }

    @Test
    fun `menu vacio no publica nada`() {
        assertEquals(emptyList<MenuItem>(), elegirAccesosRapidos(emptyList()))
    }
}
