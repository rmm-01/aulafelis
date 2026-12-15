package com.aulafelis.app.data.repository

import com.aulafelis.app.data.local.dao.NotificacionDao
import com.aulafelis.app.data.local.entity.NotificacionEntity
import com.aulafelis.app.data.network.api.NotificacionesApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.notificaciones.NotificacionActivaDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi

class NotificacionOfflineRepositoryTest {

    private lateinit var api: NotificacionesApi
    private lateinit var dao: NotificacionDao
    private lateinit var repo: NotificacionOfflineRepository

    private val avisoDto = NotificacionActivaDto(
        id = 1, titulo = "Aviso", mensaje = "Reunión mañana",
        tipo = "aviso", prioridad = "alta", icono = "event", dismissible = true
    )

    private val avisoEntity = NotificacionEntity(
        id = 1, titulo = "Aviso", mensaje = "Reunión mañana",
        tipo = "aviso", prioridad = "alta", icono = "event", dismissible = true
    )

    @Before
    fun setUp() {
        api = mockk()
        dao = mockk(relaxed = true)
        repo = NotificacionOfflineRepository(api, dao)
    }

    @Test
    fun `getNotificaciones API exitosa guarda en cache`() = runTest {
        coEvery { api.getNotificacionesActivas() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(avisoDto)))

        val result = repo.getNotificaciones()

        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull()?.size)
        assertEquals("Aviso", result.getOrNull()?.first()?.titulo)
        coVerify { dao.reemplazar(any()) }
    }

    @Test
    fun `getNotificaciones API falla con cache retorna cache`() = runTest {
        coEvery { api.getNotificacionesActivas() } throws Exception("timeout")
        coEvery { dao.getAll() } returns listOf(avisoEntity)

        val result = repo.getNotificaciones()

        assertTrue(result.isSuccess)
        assertEquals("Aviso", result.getOrNull()?.first()?.titulo)
    }

    @Test
    fun `getNotificaciones API falla sin cache retorna failure`() = runTest {
        coEvery { api.getNotificacionesActivas() } throws Exception("timeout")
        coEvery { dao.getAll() } returns emptyList()

        val result = repo.getNotificaciones()

        assertTrue(result.isFailure)
    }

    @Test
    fun `getNotificaciones HTTP error con cache retorna cache`() = runTest {
        coEvery { api.getNotificacionesActivas() } returns
            RespuestaApi.error(500)
        coEvery { dao.getAll() } returns listOf(avisoEntity)

        val result = repo.getNotificaciones()

        assertTrue(result.isSuccess)
        assertEquals("Aviso", result.getOrNull()?.first()?.titulo)
    }

    @Test
    fun `getNotificaciones HTTP error sin cache retorna failure`() = runTest {
        coEvery { api.getNotificacionesActivas() } returns
            RespuestaApi.error(404)
        coEvery { dao.getAll() } returns emptyList()

        val result = repo.getNotificaciones()

        assertTrue(result.isFailure)
    }

    @Test
    fun `limpiarCache borra toda la tabla`() = runTest {
        repo.limpiarCache()

        coVerify { dao.borrarTodo() }
    }

    @Test
    fun `dto a entity conserva todos los campos`() = runTest {
        coEvery { api.getNotificacionesActivas() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(avisoDto)))

        repo.getNotificaciones()

        coVerify {
            dao.reemplazar(match { entities ->
                entities.size == 1 &&
                entities[0].id == 1 &&
                entities[0].prioridad == "alta" &&
                entities[0].icono == "event" &&
                entities[0].dismissible
            })
        }
    }
}
