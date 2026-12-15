package com.aulafelis.app.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkTest {

    @Test
    fun `notificaciones resuelve a NavRoutes NOTIFICACIONES`() {
        val result = DeepLink("notificaciones", null).resolveNavRoute()
        assertEquals(NavRoutes.NOTIFICACIONES, result)
    }

    @Test
    fun `mensajeria resuelve a NavRoutes mensajeria sin preseleccion`() {
        val result = DeepLink("mensajeria", null).resolveNavRoute()
        assertEquals(NavRoutes.mensajeria(), result)
    }

    @Test
    fun `foro resuelve a NavRoutes FORO`() {
        val result = DeepLink("foro", null).resolveNavRoute()
        assertEquals(NavRoutes.FORO, result)
    }

    @Test
    fun `asistencia resuelve a NavRoutes ASISTENCIA`() {
        val result = DeepLink("asistencia", null).resolveNavRoute()
        assertEquals(NavRoutes.ASISTENCIA, result)
    }

    @Test
    fun `asistencia_director resuelve a NavRoutes ASISTENCIA_DIRECTOR`() {
        val result = DeepLink("asistencia_director", null).resolveNavRoute()
        assertEquals(NavRoutes.ASISTENCIA_DIRECTOR, result)
    }

    @Test
    fun `asistencia_curso resuelve a NavRoutes ASISTENCIA_CURSO`() {
        val result = DeepLink("asistencia_curso", null).resolveNavRoute()
        assertEquals(NavRoutes.ASISTENCIA_CURSO, result)
    }

    @Test
    fun `horario resuelve a NavRoutes HORARIO`() {
        val result = DeepLink("horario", null).resolveNavRoute()
        assertEquals(NavRoutes.HORARIO, result)
    }

    @Test
    fun `calificaciones resuelve a NavRoutes CALIFICACIONES`() {
        val result = DeepLink("calificaciones", null).resolveNavRoute()
        assertEquals(NavRoutes.CALIFICACIONES, result)
    }

    @Test
    fun `cursos resuelve a NavRoutes CURSOS`() {
        val result = DeepLink("cursos", null).resolveNavRoute()
        assertEquals(NavRoutes.CURSOS, result)
    }

    @Test
    fun `salones resuelve a NavRoutes SALONES`() {
        val result = DeepLink("salones", null).resolveNavRoute()
        assertEquals(NavRoutes.SALONES, result)
    }

    @Test
    fun `usuarios resuelve a NavRoutes USUARIOS`() {
        val result = DeepLink("usuarios", null).resolveNavRoute()
        assertEquals(NavRoutes.USUARIOS, result)
    }

    @Test
    fun `permisos-salud resuelve a NavRoutes PERMISOS_SALUD`() {
        val result = DeepLink("permisos-salud", null).resolveNavRoute()
        assertEquals(NavRoutes.PERMISOS_SALUD, result)
    }

    @Test
    fun `contenido_curso con targetId valido resuelve ruta con horarioId`() {
        val result = DeepLink("contenido_curso", "42").resolveNavRoute()
        assertEquals("contenido_curso/42", result)
    }

    @Test
    fun `contenido_curso sin targetId retorna null`() {
        val result = DeepLink("contenido_curso", null).resolveNavRoute()
        assertNull(result)
    }

    @Test
    fun `contenido_curso con targetId no numerico retorna null`() {
        val result = DeepLink("contenido_curso", "abc").resolveNavRoute()
        assertNull(result)
    }

    @Test
    fun `gap_asistencia resuelve a NavRoutes GAP_ASISTENCIA`() {
        val result = DeepLink("gap_asistencia", null).resolveNavRoute()
        assertEquals(NavRoutes.GAP_ASISTENCIA, result)
    }

    @Test
    fun `cierre_asistencia resuelve a NavRoutes CIERRE_ASISTENCIA`() {
        val result = DeepLink("cierre_asistencia", null).resolveNavRoute()
        assertEquals(NavRoutes.CIERRE_ASISTENCIA, result)
    }

    @Test
    fun `ruta desconocida retorna null`() {
        val result = DeepLink("pantalla_inexistente", null).resolveNavRoute()
        assertNull(result)
    }
}
