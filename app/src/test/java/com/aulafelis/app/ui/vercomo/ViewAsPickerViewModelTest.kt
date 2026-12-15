package com.aulafelis.app.ui.vercomo

import com.aulafelis.app.domain.model.ViewAsIdentity
import com.aulafelis.app.core.session.ViewAsSessionHolder
import com.aulafelis.app.data.network.api.UsuariosApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.usuarios.ViewAsSujetoDto
import com.aulafelis.app.data.network.dto.usuarios.ViewAsSujetosResultDto
import com.aulafelis.app.domain.model.Rol
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi

@OptIn(ExperimentalCoroutinesApi::class)
class ViewAsPickerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var usuariosApi: UsuariosApi
    private lateinit var viewAsSessionHolder: ViewAsSessionHolder
    private lateinit var viewModel: ViewAsPickerViewModel

    private fun sujeto(id: Long, nombre: String, rol: String = Rol.PROFESOR) =
        ViewAsSujetoDto(id = id, nombreCompleto = nombre, rol = rol, dni = "1234567$id")

    private fun resultado(vararg s: ViewAsSujetoDto) =
        RespuestaApi.exito(ApiResponse(success = true, data = ViewAsSujetosResultDto(s.toList(), s.size)))

    @Before
    fun setUp() {
        kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
        usuariosApi = mockk()
        viewAsSessionHolder = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        kotlinx.coroutines.Dispatchers.resetMain()
    }

    @Test
    fun `carga inicial busca profesores en view-as sujetos, no en sistema usuarios`() = runTest {
        coEvery { usuariosApi.buscarSujetosViewAs(Rol.PROFESOR, null) } returns resultado(sujeto(1, "Ana"))

        viewModel = ViewAsPickerViewModel(usuariosApi, viewAsSessionHolder)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("Ana"), viewModel.uiState.value.usuarios.map { it.nombreCompleto })
        coVerify(exactly = 0) { usuariosApi.listar(rol = any()) }
    }

    @Test
    fun `error de servidor setea error`() = runTest {
        coEvery { usuariosApi.buscarSujetosViewAs(any(), any()) } returns RespuestaApi.error(403)

        viewModel = ViewAsPickerViewModel(usuariosApi, viewAsSessionHolder)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `cambiarRol busca con el nuevo rol`() = runTest {
        coEvery { usuariosApi.buscarSujetosViewAs(Rol.PROFESOR, null) } returns resultado()
        coEvery { usuariosApi.buscarSujetosViewAs(Rol.ESTUDIANTE, null) } returns resultado(sujeto(2, "Beto", Rol.ESTUDIANTE))

        viewModel = ViewAsPickerViewModel(usuariosApi, viewAsSessionHolder)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cambiarRol(Rol.ESTUDIANTE)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(Rol.ESTUDIANTE, viewModel.uiState.value.rolSeleccionado)
        assertEquals(listOf("Beto"), viewModel.uiState.value.usuarios.map { it.nombreCompleto })
    }

    @Test
    fun `busqueda se envia al servidor con debounce`() = runTest {
        coEvery { usuariosApi.buscarSujetosViewAs(Rol.PROFESOR, null) } returns resultado(sujeto(1, "Ana"), sujeto(2, "Luis"))
        coEvery { usuariosApi.buscarSujetosViewAs(Rol.PROFESOR, "lu") } returns resultado(sujeto(2, "Luis"))

        viewModel = ViewAsPickerViewModel(usuariosApi, viewAsSessionHolder)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.busqueda.value = "l"
        viewModel.busqueda.value = "lu"
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { usuariosApi.buscarSujetosViewAs(Rol.PROFESOR, "l") }
        assertEquals(listOf("Luis"), viewModel.uiState.value.usuarios.map { it.nombreCompleto })
    }

    @Test
    fun `iniciarComo delega en ViewAsSessionHolder y marca iniciado`() = runTest {
        coEvery { usuariosApi.buscarSujetosViewAs(any(), any()) } returns resultado(sujeto(7, "Ana"))

        viewModel = ViewAsPickerViewModel(usuariosApi, viewAsSessionHolder)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.iniciarComo(viewModel.uiState.value.usuarios.first())
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { viewAsSessionHolder.iniciar(ViewAsIdentity(7, Rol.PROFESOR, "Ana")) }
        assertTrue(viewModel.uiState.value.iniciado)
    }
}
