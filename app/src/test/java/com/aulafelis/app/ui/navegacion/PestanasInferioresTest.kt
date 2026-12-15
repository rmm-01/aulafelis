package com.aulafelis.app.ui.navegacion

import com.aulafelis.app.core.navigation.NavRoutes
import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.ui.home.menuVisible
import org.junit.Assert.assertEquals
import org.junit.Test

class PestanasInferioresTest {

    private fun titulos(rol: String, sinCapability: Set<String> = emptySet()) =
        pestanasPara(rol, menuVisible(rol) { it !in sinCapability }).map { it.titulo }

    @Test
    fun `cada rol recibe Inicio, sus pestanas y Mas`() {
        assertEquals(listOf("Inicio", "Horario", "Asistencia", "Mensajes", "Más"), titulos(Rol.PROFESOR))
        assertEquals(listOf("Inicio", "Horario", "Notas", "Mensajes", "Más"), titulos(Rol.ESTUDIANTE))
        assertEquals(listOf("Inicio", "Asistencia", "Notas", "Más"), titulos(Rol.APODERADO))
        assertEquals(listOf("Inicio", "Asistencias", "Horarios", "Avisos", "Más"), titulos(Rol.DIRECTOR))
    }

    @Test
    fun `sin la capability la pestana no aparece`() {
        assertEquals(listOf("Inicio", "Horario", "Notas", "Más"), titulos(Rol.ESTUDIANTE, setOf("MENSAJERIA_ESTUDIANTE_PAGE_USE")))
    }

    @Test
    fun `sin capabilities cargadas solo quedan Inicio y Mas`() {
        assertEquals(listOf("Inicio", "Más"), pestanasPara(Rol.PROFESOR, emptyList()).map { it.titulo })
    }

    @Test
    fun `la pestana activa es la raiz mas reciente de la pila, aun dentro de ella`() {
        val p = pestanasPara(Rol.ESTUDIANTE, menuVisible(Rol.ESTUDIANTE) { true })
        assertEquals("Horario", pestanaActiva(p, listOf(NavRoutes.HOME, NavRoutes.HORARIO, NavRoutes.CONTENIDO_CURSO)).titulo)
        assertEquals("Mensajes", pestanaActiva(p, listOf(NavRoutes.HOME, NavRoutes.MENSAJERIA)).titulo)
        assertEquals("Inicio", pestanaActiva(p, listOf(NavRoutes.HOME, NavRoutes.SETTINGS)).titulo)
        assertEquals("Más", pestanaActiva(p, listOf(NavRoutes.HOME, NavRoutes.MAS, NavRoutes.CALENDARIO)).titulo)
    }
}
