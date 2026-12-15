/**
 * Tests para NotificacionesViewModel.
 *
 * El backend expone avisos del sistema activos (no notificaciones personales).
 * No hay estado de lectura — solo descarte local de dismissible.
 *
 * Cubre:
 *   - Carga exitosa de avisos activos
 *   - Error de carga muestra mensaje
 *   - Descartar aviso lo oculta de visibles
 *   - Estado inicial isLoading
 */
package com.aulafelis.app.ui.notificaciones

import com.aulafelis.app.data.network.dto.notificaciones.NotificacionActivaDto
import com.aulafelis.app.data.repository.NotificacionOfflineRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificacionesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repo: NotificacionOfflineRepository
    private lateinit var viewModel: NotificacionesViewModel

    private val aviso1 = NotificacionActivaDto(
        id = 1, titulo = "Reunión docentes", mensaje = "Mañana a las 8am",
        tipo = "aviso", prioridad = "alta", icono = "event", dismissible = true
    )
    private val aviso2 = NotificacionActivaDto(
        id = 2, titulo = "Mantenimiento", mensaje = "Sábado 2pm",
        tipo = "sistema", prioridad = "media", icono = "info", dismissible = false
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repo = mockk()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `carga exitosa muestra avisos activos`() = runTest {
        coEvery { repo.getNotificaciones() } returns Result.success(listOf(aviso1, aviso2))

        viewModel = NotificacionesViewModel(repo)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.notificaciones.size)
        assertEquals(2, state.visibles.size)
        assertTrue(!state.isLoading)
    }

    @Test
    fun `carga fallida muestra error`() = runTest {
        coEvery { repo.getNotificaciones() } returns Result.failure(Exception("Sin conexión"))

        viewModel = NotificacionesViewModel(repo)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.error!!.contains("Sin conexión"))
    }

    @Test
    fun `descartar aviso lo oculta de visibles`() = runTest {
        coEvery { repo.getNotificaciones() } returns Result.success(listOf(aviso1, aviso2))

        viewModel = NotificacionesViewModel(repo)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.descartar(aviso1.id)

        val state = viewModel.uiState.value
        assertEquals(2, state.notificaciones.size)
        assertEquals(1, state.visibles.size)
        assertEquals(aviso2.id, state.visibles[0].id)
    }

    @Test
    fun `descartar multiples avisos los oculta todos`() = runTest {
        coEvery { repo.getNotificaciones() } returns Result.success(listOf(aviso1, aviso2))

        viewModel = NotificacionesViewModel(repo)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.descartar(aviso1.id)
        viewModel.descartar(aviso2.id)

        assertEquals(0, viewModel.uiState.value.visibles.size)
    }

    @Test
    fun `estado inicial es isLoading true`() = runTest {
        coEvery { repo.getNotificaciones() } returns Result.success(emptyList())

        viewModel = NotificacionesViewModel(repo)

        assertTrue(viewModel.uiState.value.isLoading)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(!viewModel.uiState.value.isLoading)
    }

    @Test
    fun `recargar limpia error previo`() = runTest {
        coEvery { repo.getNotificaciones() } returns Result.failure(Exception("error"))

        viewModel = NotificacionesViewModel(repo)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.error)

        coEvery { repo.getNotificaciones() } returns Result.success(listOf(aviso1))
        viewModel.cargar()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(null, viewModel.uiState.value.error)
        assertEquals(1, viewModel.uiState.value.notificaciones.size)
    }

    @Test
    fun `lista vacia no genera error`() = runTest {
        coEvery { repo.getNotificaciones() } returns Result.success(emptyList())

        viewModel = NotificacionesViewModel(repo)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.notificaciones.size)
        assertEquals(null, viewModel.uiState.value.error)
    }

    @Test
    fun `descartar id inexistente no afecta visibles`() = runTest {
        coEvery { repo.getNotificaciones() } returns Result.success(listOf(aviso1))

        viewModel = NotificacionesViewModel(repo)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.descartar(999)

        assertEquals(1, viewModel.uiState.value.visibles.size)
    }
}
