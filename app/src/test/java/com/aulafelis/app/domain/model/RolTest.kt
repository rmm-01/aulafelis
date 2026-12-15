package com.aulafelis.app.domain.model

import org.junit.Assert.*
import org.junit.Test

class RolTest {

    @Test
    fun `TODOS contiene los 8 roles del sistema`() {
        assertEquals(8, Rol.TODOS.size)
        assertTrue(Rol.TODOS.contains(Rol.DIRECTOR))
        assertTrue(Rol.TODOS.contains(Rol.ASISTENTE_ADMINISTRATIVO))
        assertTrue(Rol.TODOS.contains(Rol.PROMOTOR))
        assertTrue(Rol.TODOS.contains(Rol.COORDINADOR_ACADEMICO))
        assertTrue(Rol.TODOS.contains(Rol.PROFESOR))
        assertTrue(Rol.TODOS.contains(Rol.APODERADO))
        assertTrue(Rol.TODOS.contains(Rol.ESTUDIANTE))
        assertTrue(Rol.TODOS.contains(Rol.ADMINISTRADOR))
    }

    @Test
    fun `ADMINISTRATIVOS contiene exactamente los 5 roles admin`() {
        assertEquals(5, Rol.ADMINISTRATIVOS.size)
        assertTrue(Rol.ADMINISTRATIVOS.contains(Rol.DIRECTOR))
        assertTrue(Rol.ADMINISTRATIVOS.contains(Rol.ASISTENTE_ADMINISTRATIVO))
        assertTrue(Rol.ADMINISTRATIVOS.contains(Rol.COORDINADOR_ACADEMICO))
        assertTrue(Rol.ADMINISTRATIVOS.contains(Rol.PROMOTOR))
        assertTrue(Rol.ADMINISTRATIVOS.contains(Rol.ADMINISTRADOR))
        assertFalse(Rol.ADMINISTRATIVOS.contains(Rol.PROFESOR))
        assertFalse(Rol.ADMINISTRATIVOS.contains(Rol.ESTUDIANTE))
        assertFalse(Rol.ADMINISTRATIVOS.contains(Rol.APODERADO))
    }

    @Test
    fun `ROLES_DIRECTOR contiene Director Promotor CoordinadorAcademico y Administrador`() {
        assertEquals(4, Rol.ROLES_DIRECTOR.size)
        assertTrue(Rol.ROLES_DIRECTOR.contains(Rol.DIRECTOR))
        assertTrue(Rol.ROLES_DIRECTOR.contains(Rol.PROMOTOR))
        assertTrue(Rol.ROLES_DIRECTOR.contains(Rol.COORDINADOR_ACADEMICO))
        assertTrue(Rol.ROLES_DIRECTOR.contains(Rol.ADMINISTRADOR))
        assertFalse(Rol.ROLES_DIRECTOR.contains(Rol.ASISTENTE_ADMINISTRATIVO))
    }

    @Test
    fun `constantes de rol coinciden con valores del backend`() {
        assertEquals("Director", Rol.DIRECTOR)
        assertEquals("Asistente Administrativo", Rol.ASISTENTE_ADMINISTRATIVO)
        assertEquals("Promotor", Rol.PROMOTOR)
        assertEquals("Coordinador Académico", Rol.COORDINADOR_ACADEMICO)
        assertEquals("Profesor", Rol.PROFESOR)
        assertEquals("Apoderado", Rol.APODERADO)
        assertEquals("Estudiante", Rol.ESTUDIANTE)
        assertEquals("Administrador", Rol.ADMINISTRADOR)
    }

    @Test
    fun `TODOS no contiene duplicados`() {
        assertEquals(Rol.TODOS.size, Rol.TODOS.distinct().size)
    }
}
