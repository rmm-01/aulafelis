package com.aulafelis.app.ui.explicaciones

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.CapabilitiesCatalogApi
import com.aulafelis.app.data.network.api.ExplicacionAdminApi
import com.aulafelis.app.data.network.api.RolesApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.explicaciones.ExplicacionAdminDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExplicacionesAdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: ExplicacionAdminApi
    private lateinit var rolesApi: RolesApi
    private lateinit var capabilitiesApi: CapabilitiesCatalogApi
    private lateinit var viewModel: ExplicacionesAdminViewModel

    private fun explicacion(id: Int, ancla: String, rolId: Int? = null) = ExplicacionAdminDto(
        id = id, ancla = ancla, rolId = rolId, rolNombre = null, texto = "Texto de $ancla",
        capabilityId = null, capabilityCodigo = null, estado = true, rowVersion = "AAAA"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
        rolesApi = mockk()
        capabilitiesApi = mockk()
        coEvery { rolesApi.getRoles() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { capabilitiesApi.listar() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `carga inicial trae las explicaciones`() = runTest {
        coEvery { api.listar() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(explicacion(1, "home.accesos_rapidos")))
        )

        viewModel = ExplicacionesAdminViewModel(api, rolesApi, capabilitiesApi)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.todas.size)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `error HTTP al listar setea error`() = runTest {
        coEvery { api.listar() } returns RespuestaApi.error(500)

        viewModel = ExplicacionesAdminViewModel(api, rolesApi, capabilitiesApi)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `busqueda filtra por ancla o texto`() = runTest {
        coEvery { api.listar() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(
                explicacion(1, "home.accesos_rapidos"),
                explicacion(2, "calificaciones.promedio_general")
            ))
        )

        viewModel = ExplicacionesAdminViewModel(api, rolesApi, capabilitiesApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.busqueda.value = "calificaciones"
        testDispatcher.scheduler.advanceTimeBy(350)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.listaFiltrada.value.size)
        assertEquals("calificaciones.promedio_general", viewModel.listaFiltrada.value.first().ancla)
    }

    @Test
    fun `guardar sin ancla setea errorGuardado y no llama al api`() = runTest {
        coEvery { api.listar() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        viewModel = ExplicacionesAdminViewModel(api, rolesApi, capabilitiesApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.guardar("", null, "texto valido", null)

        assertNotNull(viewModel.uiState.value.errorGuardado)
        coVerify(exactly = 0) { api.crear(any()) }
    }

    @Test
    fun `guardar sin texto setea errorGuardado y no llama al api`() = runTest {
        coEvery { api.listar() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        viewModel = ExplicacionesAdminViewModel(api, rolesApi, capabilitiesApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.guardar("home.ancla", null, "", null)

        assertNotNull(viewModel.uiState.value.errorGuardado)
        coVerify(exactly = 0) { api.crear(any()) }
    }

    @Test
    fun `crear exitoso cierra el dialog y recarga`() = runTest {
        coEvery { api.listar() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = explicacion(1, "home.x")))

        viewModel = ExplicacionesAdminViewModel(api, rolesApi, capabilitiesApi)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirDialogCrear()

        viewModel.guardar("home.x", null, "Explica X", null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertEquals("Explicación creada", viewModel.uiState.value.mensajeExito)
        coVerify(exactly = 2) { api.listar() } // carga inicial + recarga tras guardar
    }

    @Test
    fun `actualizar exitoso manda el rowVersion del editando`() = runTest {
        val original = explicacion(1, "home.x", rolId = 2)
        coEvery { api.listar() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(original)))
        coEvery { api.actualizar(1, any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = original))

        viewModel = ExplicacionesAdminViewModel(api, rolesApi, capabilitiesApi)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirDialogEditar(original)

        viewModel.guardar("home.x", 2, "Texto nuevo", null)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { api.actualizar(1, match { it.rowVersion == "AAAA" && it.texto == "Texto nuevo" }) }
        assertEquals("Explicación actualizada", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `guardar con error HTTP deja el dialog abierto`() = runTest {
        coEvery { api.listar() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.crear(any()) } returns RespuestaApi.error(400, """{"mensaje":"Ya existe un default para esa ancla"}""")

        viewModel = ExplicacionesAdminViewModel(api, rolesApi, capabilitiesApi)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirDialogCrear()

        viewModel.guardar("home.x", null, "Texto", null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.dialogAbierto)
        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `eliminar exitoso la saca de la lista`() = runTest {
        coEvery { api.listar() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(explicacion(1, "home.x")))
        )
        coEvery { api.eliminar(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))

        viewModel = ExplicacionesAdminViewModel(api, rolesApi, capabilitiesApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.todas.isEmpty())
        assertEquals("Explicación eliminada", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `eliminar con error HTTP no la saca de la lista`() = runTest {
        coEvery { api.listar() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = listOf(explicacion(1, "home.x")))
        )
        coEvery { api.eliminar(1) } returns RespuestaApi.error(500)

        viewModel = ExplicacionesAdminViewModel(api, rolesApi, capabilitiesApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.todas.size)
        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `limpiarMensajeExito y limpiarErrorGuardado resetean sus campos`() = runTest {
        coEvery { api.listar() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        viewModel = ExplicacionesAdminViewModel(api, rolesApi, capabilitiesApi)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.guardar("", null, "", null) // fuerza errorGuardado
        viewModel.limpiarErrorGuardado()
        assertNull(viewModel.uiState.value.errorGuardado)
    }
}
