package com.aulafelis.app.ui.permisosgestion

import com.aulafelis.app.data.network.api.CapabilitiesCatalogApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.permisos.CapabilityCatalogDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

@OptIn(ExperimentalCoroutinesApi::class)
class VistasViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: CapabilitiesCatalogApi
    private lateinit var viewModel: VistasViewModel

    private val capabilities = listOf(
        CapabilityCatalogDto(id = 1, codigo = "ADMIN_CURSOS", nombre = "Cursos Admin", modulo = "Academico", orden = 1),
        CapabilityCatalogDto(id = 2, codigo = "PROFESOR_HORARIOS", nombre = "Horarios Profesor", modulo = "Profesor", orden = 2),
        CapabilityCatalogDto(id = 3, codigo = "ESTUDIANTE_NOTAS", nombre = "Notas Estudiante", modulo = "Estudiante", orden = 3)
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk(relaxed = true)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun mockCargaExitosa() {
        coEvery { api.listar() } returns RespuestaApi.exito(ApiResponse(data = capabilities))
    }

    @Test
    fun `carga capabilities exitosamente`() = runTest {
        mockCargaExitosa()
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(3, state.capabilities.size)
        assertEquals(3, state.modulos.size)
    }

    @Test
    fun `error HTTP setea error`() = runTest {
        coEvery { api.listar() } returns RespuestaApi.error(500)
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `busqueda filtra por nombre`() = runTest {
        mockCargaExitosa()
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscar("Horarios")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.filtradas.size)
        assertEquals("Horarios Profesor", viewModel.uiState.value.filtradas[0].nombre)
    }

    @Test
    fun `busqueda filtra por modulo`() = runTest {
        mockCargaExitosa()
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscar("Estudiante")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.filtradas.size)
    }

    @Test
    fun `crear capability exitosamente cierra dialog`() = runTest {
        mockCargaExitosa()
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse(data = capabilities[0]))
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.guardar("NUEVO_CAP", "Nuevo Módulo", "General", null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        coVerify { api.crear(match { it.codigo == "NUEVO_CAP" }) }
    }

    @Test
    fun `editar capability exitosamente`() = runTest {
        mockCargaExitosa()
        coEvery { api.actualizar(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = capabilities[0]))
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(capabilities[0])
        viewModel.guardar("ADMIN_CURSOS", "Cursos Editado", "Academico", null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        coVerify { api.actualizar(1, any()) }
    }

    @Test
    fun `guardar con codigo vacio setea error`() = runTest {
        mockCargaExitosa()
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardar("", "Nombre", "Modulo", null)

        assertEquals("El código es obligatorio", viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `guardar con nombre vacio setea error`() = runTest {
        mockCargaExitosa()
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardar("CODE", "", "Modulo", null)

        assertEquals("El nombre es obligatorio", viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `eliminar remueve de la lista`() = runTest {
        mockCargaExitosa()
        coEvery { api.eliminar(2) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(2)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.capabilities.size)
        assertNull(viewModel.uiState.value.capabilities.find { it.id == 2 })
    }

    @Test
    fun `doble click en eliminar es ignorado`() = runTest {
        mockCargaExitosa()
        coEvery { api.eliminar(1) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.eliminar(1) }
    }

    @Test
    fun `cerrarDialog limpia estado`() = runTest {
        mockCargaExitosa()
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(capabilities[0])
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.cerrarDialog()
        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editando)
    }

    @Test
    fun `crear capability exitoso setea mensajeExito`() = runTest {
        mockCargaExitosa()
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse(data = capabilities[0]))
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardar("NUEVO_CAP", "Nuevo Módulo", "General", null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Capability creada", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        mockCargaExitosa()
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse(data = capabilities[0]))
        viewModel = VistasViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardar("NUEVO_CAP", "Nuevo Módulo", "General", null)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }
}
