package com.aulafelis.app.ui.administracion

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.AdministracionApi
import com.aulafelis.app.data.network.dto.administracion.ActualizarEstudianteRequest
import com.aulafelis.app.data.network.dto.administracion.CrearEstudianteRequest
import com.aulafelis.app.data.network.dto.administracion.EstudianteListaDto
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
class EstudiantesAdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: AdministracionApi
    private lateinit var sesion: Sesion
    private lateinit var viewModel: EstudiantesAdminViewModel

    private val estudiante = EstudianteListaDto(
        id = 1, dni = "12345678", nombreCompleto = "Pérez Juan",
        grado = "3°", seccion = "A", estado = true, rowVersion = "abc"
    )

    private fun duplicadoResponse() = RespuestaApi.error<ApiResponse<Unit>>(409, """{"detail":"Ya existe un Estudiante activo con este nombre","errorCode":"DUPLICATE_NAME_MATCH",
            "duplicateMatch":{"codID":9,"dniPartial":"***5678","grado":"3°","seccion":"A"}}""")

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

    @Test
    fun `carga estudiantes exitosamente`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(estudiante)))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.estudiantes.size)
        assertEquals("12345678", state.estudiantes[0].dni)
    }

    @Test
    fun `error HTTP setea error`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.error(500)
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `busqueda filtra por nombre`() = runTest {
        val est2 = estudiante.copy(id = 2, nombreCompleto = "García María", dni = "87654321")
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(estudiante, est2)))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscar("García")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.filtrados.size)
        assertEquals("García María", viewModel.uiState.value.filtrados[0].nombreCompleto)
    }

    @Test
    fun `busqueda filtra por DNI`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(estudiante)))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscar("12345")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.filtrados.size)
    }

    @Test
    fun `crear estudiante exitosamente cierra dialog`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearEstudiante(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.crear(CrearEstudianteRequest(
            dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun `crear con error setea errorGuardado`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearEstudiante(any()) } returns RespuestaApi.error(400)
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearEstudianteRequest(
            dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `actualizar estudiante exitosamente`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(estudiante)))
        coEvery { api.actualizarEstudiante(eq(1), any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(estudiante)
        assertNotNull(viewModel.uiState.value.editando)

        viewModel.actualizar(1, ActualizarEstudianteRequest(
            nombres = "Juan", apellidos = "Pérez", sedeId = 1, rowVersion = "abc"
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editando)
    }

    @Test
    fun `eliminar setea y limpia operandoId`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(estudiante)))
        coEvery { api.eliminarEstudiante(1) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        coVerify { api.eliminarEstudiante(1) }
    }

    @Test
    fun `doble click en eliminar es ignorado`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(estudiante)))
        coEvery { api.eliminarEstudiante(1) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.eliminarEstudiante(1) }
    }

    @Test
    fun `cerrarDialog limpia estado`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(estudiante)
        viewModel.cerrarDialog()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editando)
    }

    @Test
    fun `sedeId retorna 1 cuando token tiene -1`() = runTest {
        every { sesion.getSedeId() } returns -1
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = EstudiantesAdminViewModel(api, sesion)

        assertEquals(1, viewModel.sedeId)
    }

    @Test
    fun `crear exitoso setea mensajeExito`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearEstudiante(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearEstudianteRequest(
            dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Estudiante creado", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearEstudiante(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearEstudianteRequest(
            dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1
        ))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `crear con nombre duplicado setea duplicadoDetectado sin cerrar dialog`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearEstudiante(any()) } returns duplicadoResponse()
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.crear(CrearEstudianteRequest(dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.duplicadoDetectado)
        assertEquals("***5678", state.duplicadoDetectado?.dniPartial)
        assertTrue(state.dialogAbierto)
        assertNull(state.errorGuardado)
    }

    @Test
    fun `confirmarDuplicadoYGuardar reenvia creacion con confirmarDuplicado true`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearEstudiante(match { !it.confirmarDuplicado }) } returns duplicadoResponse()
        coEvery { api.crearEstudiante(match { it.confirmarDuplicado }) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearEstudianteRequest(dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.duplicadoDetectado)

        viewModel.confirmarDuplicadoYGuardar()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.duplicadoDetectado)
        assertFalse(viewModel.uiState.value.dialogAbierto)
        coVerify { api.crearEstudiante(match { it.confirmarDuplicado }) }
    }

    @Test
    fun `cancelarDuplicado limpia el estado sin reintentar`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearEstudiante(any()) } returns duplicadoResponse()
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearEstudianteRequest(dni = "11111111", nombres = "Test", apellidos = "User", sedeId = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cancelarDuplicado()

        assertNull(viewModel.uiState.value.duplicadoDetectado)
        coVerify(exactly = 1) { api.crearEstudiante(any()) }
    }

    @Test
    fun `actualizar con nombre duplicado setea duplicadoDetectado`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(estudiante)))
        coEvery { api.actualizarEstudiante(eq(1), any()) } returns duplicadoResponse()
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.actualizar(1, ActualizarEstudianteRequest(nombres = "Juan", apellidos = "Pérez", sedeId = 1, rowVersion = "abc"))
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.duplicadoDetectado)
        assertNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `toggleEstado activa estudiante inactivo`() = runTest {
        val inactivo = estudiante.copy(estado = false)
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(inactivo)))
        coEvery { api.toggleEstado(any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(inactivo)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        assertEquals("Estudiante activado", viewModel.uiState.value.mensajeExito)
        coVerify { api.toggleEstado("Estudiante", 1, any()) }
    }

    @Test
    fun `toggleEstado desactiva estudiante activo`() = runTest {
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(estudiante)))
        coEvery { api.toggleEstado(any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(estudiante)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        assertEquals("Estudiante desactivado", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `cargarSedes carga lista de sedes`() = runTest {
        val sedes = listOf(
            com.aulafelis.app.data.network.dto.administracion.SedeSimpleDto(1, "Sede Central"),
            com.aulafelis.app.data.network.dto.administracion.SedeSimpleDto(2, "Sede Norte")
        )
        coEvery { api.listarSedes() } returns RespuestaApi.exito(ApiResponse(data = sedes))
        coEvery { api.listarEstudiantes(any(), any()) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = EstudiantesAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.sedes.size)
        assertEquals("Sede Central", viewModel.uiState.value.sedes[0].nombre)
    }
}
