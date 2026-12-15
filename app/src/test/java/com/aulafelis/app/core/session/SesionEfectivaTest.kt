package com.aulafelis.app.core.session

import com.aulafelis.app.domain.model.ViewAsIdentity
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SesionEfectivaTest {

    private lateinit var tokenStorage: TokenStorage
    private lateinit var viewAsSessionHolder: ViewAsSessionHolder
    private lateinit var sesionEfectiva: SesionEfectiva

    @Before
    fun setUp() {
        tokenStorage = mockk()
        viewAsSessionHolder = mockk()
        sesionEfectiva = SesionEfectivaImpl(tokenStorage, viewAsSessionHolder)
    }

    @Test
    fun `sin sesion ver como activa delega rol a TokenStorage`() {
        every { viewAsSessionHolder.activaSync() } returns null
        every { tokenStorage.getRol() } returns "Profesor"

        assertEquals("Profesor", sesionEfectiva.rol())
    }

    @Test
    fun `sin sesion ver como activa delega entityId a TokenStorage`() {
        every { viewAsSessionHolder.activaSync() } returns null
        every { tokenStorage.getEntityId() } returns 42

        assertEquals(42, sesionEfectiva.entityId())
    }

    @Test
    fun `con sesion ver como activa devuelve la identidad impersonada`() {
        every { viewAsSessionHolder.activaSync() } returns ViewAsIdentity(entityId = 7, rol = "Profesor", nombreCompleto = "Juan Perez")

        assertEquals("Profesor", sesionEfectiva.rol())
        assertEquals(7, sesionEfectiva.entityId())
    }

    @Test
    fun `identidad impersonada tiene prioridad sobre la identidad real`() {
        every { viewAsSessionHolder.activaSync() } returns ViewAsIdentity(entityId = 7, rol = "Estudiante", nombreCompleto = "Ana Lopez")
        every { tokenStorage.getRol() } returns "Director"
        every { tokenStorage.getEntityId() } returns 1

        assertEquals("Estudiante", sesionEfectiva.rol())
        assertEquals(7, sesionEfectiva.entityId())
    }
}
