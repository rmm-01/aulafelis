package com.aulafelis.app.ui.administracion

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.AdministracionApi
import com.aulafelis.app.data.network.dto.administracion.ActualizarApoderadoRequest
import com.aulafelis.app.data.network.dto.administracion.ApoderadoListaDto
import com.aulafelis.app.data.network.dto.administracion.CrearApoderadoRequest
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
class ApoderadosAdminViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: AdministracionApi
    private lateinit var sesion: Sesion
    private lateinit var viewModel: ApoderadosAdminViewModel

    private val apoderado = ApoderadoListaDto(
        id = 1, dni = "99887766", nombreCompleto = "López Ana",
        telefono = "999111222", correo = "ana@mail.com",
        cantidadHijos = 2, estado = true, rowVersion = "xyz"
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

    private fun duplicadoResponse() = RespuestaApi.error<ApiResponse<Unit>>(409, """{"detail":"Ya existe un Apoderado activo con este nombre","errorCode":"DUPLICATE_NAME_MATCH",
            "duplicateMatch":{"codID":9,"dniPartial":"***7788","grado":null,"seccion":null}}""")

    @Test
    fun `carga apoderados exitosamente`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = listOf(apoderado)))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.apoderados.size)
        assertEquals(2, state.apoderados[0].cantidadHijos)
    }

    @Test
    fun `error HTTP setea error`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.error(500)
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `busqueda filtra por nombre`() = runTest {
        val apo2 = apoderado.copy(id = 2, nombreCompleto = "Martínez Carlos", dni = "11223344")
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = listOf(apoderado, apo2)))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscar("Martínez")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.filtrados.size)
    }

    @Test
    fun `crear apoderado exitosamente cierra dialog`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearApoderado(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.crear(CrearApoderadoRequest(
            dni = "55667788", nombres = "Test", apellidos = "Apo",
            contrasena = "1234", sedeId = 1
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
    }

    @Test
    fun `crear con error setea errorGuardado`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearApoderado(any()) } returns RespuestaApi.error(400)
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearApoderadoRequest(
            dni = "55667788", nombres = "Test", apellidos = "Apo",
            contrasena = "1234", sedeId = 1
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `eliminar setea y limpia operandoId`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = listOf(apoderado)))
        coEvery { api.eliminarApoderado(1) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        coVerify { api.eliminarApoderado(1) }
    }

    @Test
    fun `doble click en eliminar es ignorado`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = listOf(apoderado)))
        coEvery { api.eliminarApoderado(1) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.eliminarApoderado(1) }
    }

    @Test
    fun `asignarEstudiante llama API y recarga`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = listOf(apoderado)))
        coEvery { api.asignarApoderado(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.asignarEstudiante(1, 5, "Padre")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
        coVerify { api.asignarApoderado(match { it.apoderadoId == 1 && it.estudianteId == 5 && it.relacion == "Padre" }) }
    }

    @Test
    fun `desasignarEstudiante llama API y recarga`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = listOf(apoderado)))
        coEvery { api.desasignarApoderado(1, 5) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.desasignarEstudiante(1, 5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
        coVerify { api.desasignarApoderado(1, 5) }
    }

    @Test
    fun `desasignarEstudiante con error setea errorGuardado`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = listOf(apoderado)))
        coEvery { api.desasignarApoderado(1, 5) } returns RespuestaApi.error(404)
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.desasignarEstudiante(1, 5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `cerrarDialog limpia estado`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(apoderado)
        viewModel.cerrarDialog()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editando)
    }

    @Test
    fun `crear exitoso setea mensajeExito`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearApoderado(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearApoderadoRequest(
            dni = "55667788", nombres = "Test", apellidos = "Apo",
            contrasena = "1234", sedeId = 1
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Apoderado creado", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearApoderado(any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearApoderadoRequest(
            dni = "55667788", nombres = "Test", apellidos = "Apo",
            contrasena = "1234", sedeId = 1
        ))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `crear con nombre duplicado setea duplicadoDetectado sin cerrar dialog`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearApoderado(any()) } returns duplicadoResponse()
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.crear(CrearApoderadoRequest(dni = "55667788", nombres = "Test", apellidos = "Apo", contrasena = "1234", sedeId = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.duplicadoDetectado)
        assertEquals("***7788", state.duplicadoDetectado?.dniPartial)
        assertTrue(state.dialogAbierto)
        assertNull(state.errorGuardado)
    }

    @Test
    fun `confirmarDuplicadoYGuardar reenvia creacion con confirmarDuplicado true`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearApoderado(match { !it.confirmarDuplicado }) } returns duplicadoResponse()
        coEvery { api.crearApoderado(match { it.confirmarDuplicado }) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearApoderadoRequest(dni = "55667788", nombres = "Test", apellidos = "Apo", contrasena = "1234", sedeId = 1))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.duplicadoDetectado)

        viewModel.confirmarDuplicadoYGuardar()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.duplicadoDetectado)
        assertFalse(viewModel.uiState.value.dialogAbierto)
        coVerify { api.crearApoderado(match { it.confirmarDuplicado }) }
    }

    @Test
    fun `cancelarDuplicado limpia el estado sin reintentar`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crearApoderado(any()) } returns duplicadoResponse()
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearApoderadoRequest(dni = "55667788", nombres = "Test", apellidos = "Apo", contrasena = "1234", sedeId = 1))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cancelarDuplicado()

        assertNull(viewModel.uiState.value.duplicadoDetectado)
        coVerify(exactly = 1) { api.crearApoderado(any()) }
    }

    @Test
    fun `actualizar con nombre duplicado setea duplicadoDetectado`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = listOf(apoderado)))
        coEvery { api.actualizarApoderado(eq(1), any()) } returns duplicadoResponse()
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.actualizar(1, ActualizarApoderadoRequest(nombres = "Ana", apellidos = "López", sedeId = 1, rowVersion = "xyz"))
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.duplicadoDetectado)
        assertNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `toggleEstado activa apoderado inactivo`() = runTest {
        val inactivo = apoderado.copy(estado = false)
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = listOf(inactivo)))
        coEvery { api.toggleEstado(any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(inactivo)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        assertEquals("Apoderado activado", viewModel.uiState.value.mensajeExito)
        coVerify { api.toggleEstado("Apoderado", 1, any()) }
    }

    @Test
    fun `toggleEstado desactiva apoderado activo`() = runTest {
        coEvery { api.listarApoderados() } returns RespuestaApi.exito(ApiResponse(data = listOf(apoderado)))
        coEvery { api.toggleEstado(any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ApoderadosAdminViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(apoderado)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
        assertEquals("Apoderado desactivado", viewModel.uiState.value.mensajeExito)
    }
}
