package com.aulafelis.app.ui.administracion

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.AdministracionApi
import com.aulafelis.app.data.network.dto.administracion.ActualizarDirectorRequest
import com.aulafelis.app.data.network.dto.administracion.CrearDirectorRequest
import com.aulafelis.app.data.network.dto.administracion.DirectorListaDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi

@OptIn(ExperimentalCoroutinesApi::class)
class DirectoresAdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: AdministracionApi
    private lateinit var sesion: Sesion
    private lateinit var viewModel: DirectoresAdminViewModel

    private val director = DirectorListaDto(
        id = 1, dni = "12345678", nombreCompleto = "Martínez Ana",
        sede = "Sede Principal", estado = true, rowVersion = "abc"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
        sesion = mockk()
        every { sesion.getSedeId() } returns 1
        coEvery { api.listarSedes() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun duplicadoResponse() = RespuestaApi.error<ApiResponse<Unit>>(409, """{"detail":"Ya existe un Director activo con este nombre","errorCode":"DUPLICATE_NAME_MATCH",
            "duplicateMatch":{"codID":9,"dniPartial":"***5678","grado":null,"seccion":null}}""")

    @Test
    fun `carga directores exitosamente`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = listOf(director)))
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.directores.size)
    }

    @Test
    fun `error HTTP setea error`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.error(500)
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `busqueda filtra por nombre`() = runTest {
        val dir2 = director.copy(id = 2, nombreCompleto = "Ruiz Pedro", dni = "87654321")
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = listOf(director, dir2)))
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscar("Ruiz")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.filtrados.size)
    }

    @Test
    fun `crear director exitosamente cierra dialog`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearDirector(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.crear(CrearDirectorRequest(
            dni = "11111111", nombres = "Test", apellidos = "Dir", sedeId = 1, contrasena = "pass123"
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
    }

    @Test
    fun `crear con error setea errorGuardado`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearDirector(any()) } returns RespuestaApi.error(400)
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearDirectorRequest(
            dni = "11111111", nombres = "Test", apellidos = "Dir", sedeId = 1, contrasena = "pass123"
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `actualizar director exitosamente`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = listOf(director)))
        coEvery { api.actualizarDirector(eq(1), any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(director)
        viewModel.actualizar(1, ActualizarDirectorRequest(
            nombres = "Ana", apellidos = "Martínez", sedeId = 1, rowVersion = "abc"
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
    }

    @Test
    fun `eliminar setea y limpia operandoId`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = listOf(director)))
        coEvery { api.eliminarDirector(1) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        coVerify { api.eliminarDirector(1) }
    }

    @Test
    fun `doble click en eliminar es ignorado`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = listOf(director)))
        coEvery { api.eliminarDirector(1) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.eliminarDirector(1) }
    }

    @Test
    fun `cerrarDialog limpia estado`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(director)
        viewModel.cerrarDialog()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editando)
    }

    @Test
    fun `crear exitoso setea mensajeExito`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearDirector(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearDirectorRequest(
            dni = "11111111", nombres = "Test", apellidos = "Dir", sedeId = 1, contrasena = "pass123"
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Director creado", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearDirector(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearDirectorRequest(
            dni = "11111111", nombres = "Test", apellidos = "Dir", sedeId = 1, contrasena = "pass123"
        ))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `crear con nombre duplicado setea duplicadoDetectado sin cerrar dialog`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearDirector(any()) } returns duplicadoResponse()
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.crear(CrearDirectorRequest(dni = "11111111", nombres = "Test", apellidos = "Dir", sedeId = 1, contrasena = "pass123"))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.duplicadoDetectado)
        assertEquals("***5678", state.duplicadoDetectado?.dniPartial)
        assertTrue(state.dialogAbierto)
        assertNull(state.errorGuardado)
    }

    @Test
    fun `confirmarDuplicadoYGuardar reenvia creacion con confirmarDuplicado true`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearDirector(match { !it.confirmarDuplicado }) } returns duplicadoResponse()
        coEvery { api.crearDirector(match { it.confirmarDuplicado }) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearDirectorRequest(dni = "11111111", nombres = "Test", apellidos = "Dir", sedeId = 1, contrasena = "pass123"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.duplicadoDetectado)

        viewModel.confirmarDuplicadoYGuardar()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.duplicadoDetectado)
        assertFalse(viewModel.uiState.value.dialogAbierto)
        coVerify { api.crearDirector(match { it.confirmarDuplicado }) }
    }

    @Test
    fun `cancelarDuplicado limpia el estado sin reintentar`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearDirector(any()) } returns duplicadoResponse()
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearDirectorRequest(dni = "11111111", nombres = "Test", apellidos = "Dir", sedeId = 1, contrasena = "pass123"))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cancelarDuplicado()

        assertNull(viewModel.uiState.value.duplicadoDetectado)
        coVerify(exactly = 1) { api.crearDirector(any()) }
    }

    @Test
    fun `actualizar con nombre duplicado setea duplicadoDetectado`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = listOf(director)))
        coEvery { api.actualizarDirector(eq(1), any()) } returns duplicadoResponse()
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.actualizar(1, ActualizarDirectorRequest(nombres = "Ana", apellidos = "Martínez", sedeId = 1, rowVersion = "abc"))
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.duplicadoDetectado)
        assertNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `toggleEstado activa director inactivo`() = runTest {
        val inactivo = director.copy(estado = false)
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = listOf(inactivo)))
        coEvery { api.toggleEstado(any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(inactivo)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        assertEquals("Director activado", viewModel.uiState.value.mensajeExito)
        coVerify { api.toggleEstado("Director", 1, any()) }
    }

    @Test
    fun `toggleEstado desactiva director activo`() = runTest {
        coEvery { api.listarDirectores() } returns RespuestaApi.exito(ApiResponse(data = listOf(director)))
        coEvery { api.toggleEstado(any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = DirectoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(director)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        assertEquals("Director desactivado", viewModel.uiState.value.mensajeExito)
    }
}
