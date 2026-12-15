package com.aulafelis.app.ui.permisosgestion

import com.aulafelis.app.data.network.api.PermisosGestionApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.permisos.*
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
class PermisosGestionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: PermisosGestionApi
    private lateinit var viewModel: PermisosGestionViewModel

    private val catalog = listOf(
        CapabilityCatalogDto(id = 1, codigo = "ADMIN_CURSOS", nombre = "Cursos", modulo = "Academico", orden = 1),
        CapabilityCatalogDto(id = 2, codigo = "ADMIN_USUARIOS", nombre = "Usuarios", modulo = "Config", orden = 2),
        CapabilityCatalogDto(id = 3, codigo = "PROFESOR_FORO", nombre = "Foro", modulo = "Profesor", orden = 3)
    )

    private val matrixRow = RolCapabilityMatrixRowDto(rolId = 6, rolNombre = "Director", capabilityIds = listOf(1, 2))
    private val matrixRow2 = RolCapabilityMatrixRowDto(rolId = 2, rolNombre = "Profesor", capabilityIds = listOf(3))

    private fun mockCargaExitosa(
        matrix: List<RolCapabilityMatrixRowDto> = listOf(matrixRow, matrixRow2)
    ) {
        coEvery { api.getCatalog() } returns RespuestaApi.exito(ApiResponse(data = catalog))
        coEvery { api.getRolMatrix() } returns RespuestaApi.exito(ApiResponse(data = matrix))
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk(relaxed = true)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `carga catalog y matrix exitosamente`() = runTest {
        mockCargaExitosa()
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(3, state.catalog.size)
        assertEquals(2, state.matrix.size)
    }

    @Test
    fun `error HTTP setea error`() = runTest {
        coEvery { api.getCatalog() } returns RespuestaApi.error(500)
        coEvery { api.getRolMatrix() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `busqueda filtra roles por nombre`() = runTest {
        mockCargaExitosa()
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscar("Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.filtradosRol.size)
        assertEquals("Profesor", viewModel.uiState.value.filtradosRol[0].rolNombre)
    }

    @Test
    fun `guardar capabilities rol exitosamente cierra dialog`() = runTest {
        mockCargaExitosa()
        coEvery { api.setRolCapabilities(eq(6), any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditarRol(6)
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.guardarCapabilitiesRol(6, listOf(1, 2, 3))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertEquals("Capabilities del rol actualizadas", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `guardar capabilities rol con error setea errorGuardado`() = runTest {
        mockCargaExitosa()
        coEvery { api.setRolCapabilities(any(), any()) } returns RespuestaApi.error(400)
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.guardarCapabilitiesRol(6, listOf(1))
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `cargar usuario overview abre dialog`() = runTest {
        mockCargaExitosa()
        val overview = UsuarioCapabilityOverviewDto(
            entityId = 5, rolId = 2,
            inheritedCapabilityIds = listOf(3),
            grantIds = listOf(1), denyIds = emptyList()
        )
        coEvery { api.getUsuarioOverview(5, 2) } returns RespuestaApi.exito(ApiResponse(data = overview))
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarUsuarioOverview(5, 2)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.dialogAbierto)
        assertEquals(5, viewModel.uiState.value.editandoUsuarioEntityId)
        assertNotNull(viewModel.uiState.value.usuarioOverview)
    }

    @Test
    fun `guardar overrides usuario exitosamente`() = runTest {
        mockCargaExitosa()
        coEvery { api.setUsuarioOverrides(eq(5), eq(2), any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.guardarOverridesUsuario(5, 2, listOf(1), listOf(3))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertEquals("Overrides del usuario actualizados", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `buscar usuarios llama API`() = runTest {
        mockCargaExitosa()
        coEvery { api.buscarUsuarios(any(), any()) } returns RespuestaApi.exito(
            UsuarioBusquedaResultadoDto(
                usuarios = listOf(UsuarioBusquedaDto(id = 1, nombreCompleto = "Test", rol = "Profesor", dni = "12345678")),
                total = 1
            )
        )
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscarUsuarios("Test", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.busquedaUsuarios.size)
    }

    @Test
    fun `buscar usuarios con termino corto no llama API`() = runTest {
        mockCargaExitosa()
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscarUsuarios("T", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { api.buscarUsuarios(any(), any()) }
    }

    @Test
    fun `cambiar tab actualiza indice`() = runTest {
        mockCargaExitosa()
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarTab(1)
        assertEquals(1, viewModel.uiState.value.tabIndex)
    }

    @Test
    fun `cerrarDialog limpia estado`() = runTest {
        mockCargaExitosa()
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditarRol(6)
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.cerrarDialog()
        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editandoRolId)
    }

    @Test
    fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        mockCargaExitosa()
        coEvery { api.setRolCapabilities(any(), any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.guardarCapabilitiesRol(6, listOf(1))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `guardar overrides usuario con error setea errorGuardado`() = runTest {
        mockCargaExitosa()
        coEvery { api.setUsuarioOverrides(any(), any(), any()) } returns RespuestaApi.error(400)
        viewModel = PermisosGestionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.guardarOverridesUsuario(5, 2, listOf(1), emptyList())
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }
}
