package com.aulafelis.app.ui.cursos

import androidx.lifecycle.SavedStateHandle
import com.aulafelis.app.data.network.api.CursosApi
import com.aulafelis.app.data.network.api.ProfesorCursoApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.cursos.CursoListaDto
import com.aulafelis.app.data.network.dto.profesorcurso.AsignarProfesorCursoBatchRequest
import com.aulafelis.app.data.network.dto.profesorcurso.ProfesorCursoListaDto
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
import com.aulafelis.app.core.util.DateFormatters

@OptIn(ExperimentalCoroutinesApi::class)
class ProfesorCursoViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: ProfesorCursoApi
    private lateinit var cursosApi: CursosApi
    private lateinit var viewModel: ProfesorCursoViewModel

    private val savedState = SavedStateHandle(mapOf("profesorId" to 7))
    private val anio = DateFormatters.hoyLocal().year

    private val asignacion = ProfesorCursoListaDto(
        id = 1, profesorId = 7, cursoId = 10,
        cursoNombre = "Matemáticas", anio = anio
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
        cursosApi = mockk(relaxed = true)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `carga cursos del profesor exitosamente`() = runTest {
        coEvery { api.getCursosPorProfesor(7, anio) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        viewModel = ProfesorCursoViewModel(api, cursosApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.asignaciones.size)
        assertEquals("Matemáticas", state.asignaciones[0].cursoNombre)
    }

    @Test
    fun `error HTTP setea error`() = runTest {
        coEvery { api.getCursosPorProfesor(7, anio) } returns RespuestaApi.error(500)
        viewModel = ProfesorCursoViewModel(api, cursosApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `profesorId 0 no carga`() = runTest {
        viewModel = ProfesorCursoViewModel(api, cursosApi, SavedStateHandle(mapOf("profesorId" to 0)))
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isLoading)
        coVerify(exactly = 0) { api.getCursosPorProfesor(any(), any()) }
    }

    @Test
    fun `toggleCurso agrega y quita seleccion`() = runTest {
        coEvery { api.getCursosPorProfesor(7, anio) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = ProfesorCursoViewModel(api, cursosApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleCurso(10)
        assertTrue(10 in viewModel.uiState.value.seleccionados)

        viewModel.toggleCurso(10)
        assertFalse(10 in viewModel.uiState.value.seleccionados)
    }

    @Test
    fun `asignarSeleccionados envia batch y recarga`() = runTest {
        coEvery { api.getCursosPorProfesor(7, anio) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.asignarBatch(any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        viewModel = ProfesorCursoViewModel(api, cursosApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleCurso(10)
        viewModel.toggleCurso(20)
        viewModel.asignarSeleccionados()
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
        assertFalse(viewModel.uiState.value.dialogAbierto)
        coVerify { api.asignarBatch(match { it.profesorId == 7 && it.cursoIds.size == 2 }) }
    }

    @Test
    fun `asignarSeleccionados sin seleccion no hace nada`() = runTest {
        coEvery { api.getCursosPorProfesor(7, anio) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = ProfesorCursoViewModel(api, cursosApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.asignarSeleccionados()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { api.asignarBatch(any()) }
    }

    @Test
    fun `asignar con error setea errorGuardado`() = runTest {
        coEvery { api.getCursosPorProfesor(7, anio) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.asignarBatch(any()) } returns RespuestaApi.error(400)
        viewModel = ProfesorCursoViewModel(api, cursosApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleCurso(10)
        viewModel.asignarSeleccionados()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `desasignar setea operandoId y luego limpia`() = runTest {
        coEvery { api.getCursosPorProfesor(7, anio) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        coEvery { api.desasignar(1) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesorCursoViewModel(api, cursosApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.desasignar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.operandoId)
    }

    @Test
    fun `doble click en desasignar es ignorado`() = runTest {
        coEvery { api.getCursosPorProfesor(7, anio) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        coEvery { api.desasignar(1) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesorCursoViewModel(api, cursosApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.desasignar(1)
        viewModel.desasignar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.desasignar(1) }
    }

    @Test
    fun `abrirDialogAsignar filtra cursos ya asignados`() = runTest {
        coEvery { api.getCursosPorProfesor(7, anio) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        coEvery { cursosApi.listar(any(), any(), any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(data = listOf(
            CursoListaDto(id = 10, nombre = "Matemáticas"),
            CursoListaDto(id = 20, nombre = "Lenguaje")
        )))
        viewModel = ProfesorCursoViewModel(api, cursosApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogAsignar()
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.dialogAbierto)
        assertEquals(1, viewModel.uiState.value.cursosDisponibles.size)
        assertEquals("Lenguaje", viewModel.uiState.value.cursosDisponibles[0].nombre)
    }

    @Test
    fun `desasignar exitoso setea mensajeExito`() = runTest {
        coEvery { api.getCursosPorProfesor(7, anio) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        coEvery { api.desasignar(1) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesorCursoViewModel(api, cursosApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.desasignar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Curso desasignado", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        coEvery { api.getCursosPorProfesor(7, anio) } returns RespuestaApi.exito(ApiResponse(data = listOf(asignacion)))
        coEvery { api.desasignar(1) } returns RespuestaApi.exito(ApiResponse(data = Unit))
        viewModel = ProfesorCursoViewModel(api, cursosApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.desasignar(1)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `cerrarDialog limpia seleccion`() = runTest {
        coEvery { api.getCursosPorProfesor(7, anio) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = ProfesorCursoViewModel(api, cursosApi, savedState)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleCurso(10)
        viewModel.abrirDialogAsignar()
        viewModel.cerrarDialog()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertTrue(viewModel.uiState.value.seleccionados.isEmpty())
    }
}
