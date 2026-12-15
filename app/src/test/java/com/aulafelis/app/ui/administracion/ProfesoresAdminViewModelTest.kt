package com.aulafelis.app.ui.administracion

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.AdministracionApi
import com.aulafelis.app.data.network.dto.administracion.ActualizarProfesorRequest
import com.aulafelis.app.data.network.dto.administracion.CrearProfesorRequest
import com.aulafelis.app.data.network.dto.administracion.ProfesorListaDto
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
class ProfesoresAdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: AdministracionApi
    private lateinit var sesion: Sesion
    private lateinit var viewModel: ProfesoresAdminViewModel

    private val profesor = ProfesorListaDto(
        id = 1, dni = "12345678", nombreCompleto = "García Carlos",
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

    private fun duplicadoResponse() = RespuestaApi.error<ApiResponse<Unit>>(409, """{"detail":"Ya existe un Profesor activo con este nombre","errorCode":"DUPLICATE_NAME_MATCH",
            "duplicateMatch":{"codID":9,"dniPartial":"***5678","grado":null,"seccion":null}}""")

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `carga profesores exitosamente`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = listOf(profesor)))
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.profesores.size)
        assertEquals("12345678", state.profesores[0].dni)
    }

    @Test
    fun `error HTTP setea error`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.error(500)
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `busqueda filtra por nombre`() = runTest {
        val prof2 = profesor.copy(id = 2, nombreCompleto = "López María", dni = "87654321")
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = listOf(profesor, prof2)))
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscar("López")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.filtrados.size)
        assertEquals("López María", viewModel.uiState.value.filtrados[0].nombreCompleto)
    }

    @Test
    fun `crear profesor exitosamente cierra dialog`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearProfesor(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.crear(CrearProfesorRequest(
            dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1, contrasena = "pass123"
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun `crear con error setea errorGuardado`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearProfesor(any()) } returns RespuestaApi.error(400)
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearProfesorRequest(
            dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1, contrasena = "pass123"
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `actualizar profesor exitosamente`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = listOf(profesor)))
        coEvery { api.actualizarProfesor(eq(1), any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(profesor)
        assertNotNull(viewModel.uiState.value.editando)

        viewModel.actualizar(1, ActualizarProfesorRequest(
            nombres = "Carlos", apellidos = "García", sedeId = 1, rowVersion = "abc"
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editando)
    }

    @Test
    fun `eliminar setea y limpia operandoId`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = listOf(profesor)))
        coEvery { api.eliminarProfesor(1) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        coVerify { api.eliminarProfesor(1) }
    }

    @Test
    fun `doble click en eliminar es ignorado`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = listOf(profesor)))
        coEvery { api.eliminarProfesor(1) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.eliminarProfesor(1) }
    }

    @Test
    fun `cerrarDialog limpia estado`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(profesor)
        viewModel.cerrarDialog()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editando)
    }

    @Test
    fun `crear exitoso setea mensajeExito`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearProfesor(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearProfesorRequest(
            dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1, contrasena = "pass123"
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Profesor creado", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearProfesor(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearProfesorRequest(
            dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1, contrasena = "pass123"
        ))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `crear con nombre duplicado setea duplicadoDetectado sin cerrar dialog`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearProfesor(any()) } returns duplicadoResponse()
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.crear(CrearProfesorRequest(dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1, contrasena = "pass123"))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.duplicadoDetectado)
        assertEquals("***5678", state.duplicadoDetectado?.dniPartial)
        assertTrue(state.dialogAbierto)
        assertNull(state.errorGuardado)
    }

    @Test
    fun `confirmarDuplicadoYGuardar reenvia creacion con confirmarDuplicado true`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearProfesor(match { !it.confirmarDuplicado }) } returns duplicadoResponse()
        coEvery { api.crearProfesor(match { it.confirmarDuplicado }) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearProfesorRequest(dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1, contrasena = "pass123"))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.duplicadoDetectado)

        viewModel.confirmarDuplicadoYGuardar()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.duplicadoDetectado)
        assertFalse(viewModel.uiState.value.dialogAbierto)
        coVerify { api.crearProfesor(match { it.confirmarDuplicado }) }
    }

    @Test
    fun `cancelarDuplicado limpia el estado sin reintentar`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearProfesor(any()) } returns duplicadoResponse()
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearProfesorRequest(dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1, contrasena = "pass123"))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cancelarDuplicado()

        assertNull(viewModel.uiState.value.duplicadoDetectado)
        coVerify(exactly = 1) { api.crearProfesor(any()) }
    }

    @Test
    fun `actualizar con nombre duplicado setea duplicadoDetectado`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = listOf(profesor)))
        coEvery { api.actualizarProfesor(eq(1), any()) } returns duplicadoResponse()
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.actualizar(1, ActualizarProfesorRequest(nombres = "Carlos", apellidos = "García", sedeId = 1, rowVersion = "abc"))
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.duplicadoDetectado)
        assertNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `toggleEstado activa profesor inactivo`() = runTest {
        val inactivo = profesor.copy(estado = false)
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = listOf(inactivo)))
        coEvery { api.toggleEstado(any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(inactivo)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        assertEquals("Profesor activado", viewModel.uiState.value.mensajeExito)
        coVerify { api.toggleEstado("Profesor", 1, any()) }
    }

    @Test
    fun `toggleEstado desactiva profesor activo`() = runTest {
        coEvery { api.listarProfesores() } returns RespuestaApi.exito(ApiResponse(data = listOf(profesor)))
        coEvery { api.toggleEstado(any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesoresAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(profesor)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        assertEquals("Profesor desactivado", viewModel.uiState.value.mensajeExito)
    }
}
