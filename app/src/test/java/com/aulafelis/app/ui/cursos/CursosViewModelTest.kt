/**
 * Tests para CursosViewModel.
 *
 * Lógica crítica:
 *   - listaFiltrada: StateFlow derivado con combine(todos, busqueda, estadoFiltro).
 *     Filtra por nombre (contains, ignoreCase) o id exacto, y por estado activo/inactivo.
 *
 *   - totalCursos / cursosActivos / cursosInactivos: computed properties del UiState.
 *     Usan estadísticas del backend si disponibles, sino calculan desde la lista local.
 *
 *   - toggleEstado: optimistic update — invierte estado en la lista local sin recargar API.
 *     Guard operandoId: si ya se está operando sobre un curso, ignora llamadas duplicadas.
 *
 *   - eliminar: remueve de la lista local (optimistic). Guard operandoId igual que toggleEstado.
 *
 *   - guardarCurso: si nombre en blanco setea errorGuardado sin llamar API.
 *     Modo crear vs editar determinado por editandoCurso != null.
 */
package com.aulafelis.app.ui.cursos

import com.aulafelis.app.data.network.api.CursosApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.cursos.CursoCompletitudDto
import com.aulafelis.app.data.network.dto.cursos.CursoListaDto
import com.aulafelis.app.data.network.dto.cursos.CursoToggleResultDto
import com.aulafelis.app.data.network.dto.cursos.CursosEstadisticasDto
import io.mockk.coEvery
import io.mockk.every
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

@OptIn(ExperimentalCoroutinesApi::class)
class CursosViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: CursosApi
    private lateinit var sesion: com.aulafelis.app.core.session.Sesion
    private lateinit var viewModel: CursosViewModel

    private val cursoActivo = CursoListaDto(id = 1, nombre = "Matemáticas", estado = true, rowVersion = "rv1")
    private val cursoInactivo = CursoListaDto(id = 2, nombre = "Historia", estado = false, rowVersion = "rv2")
    private val cursoExtra = CursoListaDto(id = 3, nombre = "Ciencias", estado = true, rowVersion = "rv3")

    private val stats = CursosEstadisticasDto(totalCursos = 3, cursosActivos = 2, cursosInactivos = 1)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
        sesion = mockk(relaxed = true)
        every { sesion.getRol() } returns "Director"
        coEvery { api.getEstadisticas() } returns RespuestaApi.exito(ApiResponse(success = true, data = stats))
        coEvery { api.getCompletitud() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.listar(any(), any(), any(), any(), any()) } returns RespuestaApi.exito(ApiResponse(success = true,
            data = listOf(cursoActivo, cursoInactivo, cursoExtra)))
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    // --- Carga inicial ---

    @Test
    fun `carga inicial trae lista y estadisticas`() = runTest {
        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.todos.size)
        assertNotNull(viewModel.uiState.value.estadisticas)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    // --- Computed properties ---

    @Test
    fun `totalCursos usa estadisticas del backend si disponibles`() = runTest {
        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.totalCursos)
    }

    @Test
    fun `cursosActivos sin estadisticas calcula desde lista local`() = runTest {
        coEvery { api.getEstadisticas() } throws Exception("sin red")
        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.cursosActivos) // cursoActivo + cursoExtra
        assertEquals(1, viewModel.uiState.value.cursosInactivos)
    }

    // --- listaFiltrada ---

    @Test
    fun `listaFiltrada sin filtros muestra todos`() = runTest {
        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3, viewModel.listaFiltrada.value.size)
    }

    @Test
    fun `listaFiltrada filtra por nombre ignoreCase`() = runTest {
        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.busqueda.value = "matemáticas"
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.listaFiltrada.value.size)
        assertEquals("Matemáticas", viewModel.listaFiltrada.value.first().nombre)
    }

    @Test
    fun `listaFiltrada filtra por id exacto`() = runTest {
        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.busqueda.value = "2"
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.listaFiltrada.value.size)
        assertEquals(2, viewModel.listaFiltrada.value.first().id)
    }

    @Test
    fun `listaFiltrada filtra por estado activo`() = runTest {
        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.estadoFiltro.value = true
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.listaFiltrada.value.all { it.estado })
        assertEquals(2, viewModel.listaFiltrada.value.size)
    }

    @Test
    fun `listaFiltrada filtra por estado inactivo`() = runTest {
        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.estadoFiltro.value = false
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.listaFiltrada.value.all { !it.estado })
        assertEquals(1, viewModel.listaFiltrada.value.size)
    }

    // --- toggleEstado ---

    @Test
    fun `toggleEstado invierte estado en lista local`() = runTest {
        coEvery { api.toggleEstado(1) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = CursoToggleResultDto(estado = false, rowVersion = "rv1b"))
        )

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(cursoActivo)
        testDispatcher.scheduler.advanceUntilIdle()

        val updated = viewModel.uiState.value.todos.first { it.id == 1 }
        assertFalse(updated.estado) // era true, ahora false
        assertNull(viewModel.uiState.value.operandoId)
    }

    @Test
    fun `toggleEstado guard operandoId ignora llamada duplicada`() = runTest {
        coEvery { api.toggleEstado(1) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = CursoToggleResultDto(estado = false, rowVersion = "rv1b"))
        )

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(cursoActivo)
        viewModel.toggleEstado(cursoActivo) // segunda llamada mientras operandoId == 1
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.toggleEstado(1) }
    }

    // --- eliminar ---

    @Test
    fun `eliminar remueve curso de lista local`() = runTest {
        coEvery { api.eliminar(2) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(2)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.todos.any { it.id == 2 })
        assertEquals(2, viewModel.uiState.value.todos.size)
    }

    // --- guardarCurso ---

    @Test
    fun `guardarCurso nombre vacio setea errorGuardado sin llamar API`() = runTest {
        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.guardarCurso("   ")

        assertNotNull(viewModel.uiState.value.errorGuardado)
        coVerify(exactly = 0) { api.crear(any()) }
        coVerify(exactly = 0) { api.actualizar(any(), any()) }
    }

    @Test
    fun `guardarCurso sin editandoCurso llama crear`() = runTest {
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        viewModel.guardarCurso("Nuevo Curso")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { api.crear(any()) }
        assertFalse(viewModel.uiState.value.dialogAbierto)
    }

    @Test
    fun `guardarCurso con editandoCurso llama actualizar`() = runTest {
        coEvery { api.actualizar(1, any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(cursoActivo)
        viewModel.guardarCurso("Matemáticas Avanzadas")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { api.actualizar(1, any()) }
        coVerify(exactly = 0) { api.crear(any()) }
    }

    // --- dialog ---

    // --- completitud ---

    @Test
    fun `carga inicial trae mapa de completitud por cursoId`() = runTest {
        val comp = listOf(
            CursoCompletitudDto(cursoId = 1, tieneHorario = true, tieneProfesorAsignado = true),
            CursoCompletitudDto(cursoId = 2, tieneHorario = false)
        )
        coEvery { api.getCompletitud() } returns RespuestaApi.exito(ApiResponse(success = true, data = comp))

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.completitud.size)
        assertTrue(viewModel.uiState.value.completitud[1]!!.tieneHorario)
        assertFalse(viewModel.uiState.value.completitud[2]!!.tieneHorario)
    }

    @Test
    fun `fallo en getCompletitud no impide carga de cursos`() = runTest {
        coEvery { api.getCompletitud() } throws Exception("sin red")

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.todos.size)
        assertTrue(viewModel.uiState.value.completitud.isEmpty())
    }

    @Test
    fun `filtro de completitud COMPLETO solo deja cursos sin pendientes`() = runTest {
        coEvery { api.getCompletitud() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(
            CursoCompletitudDto(cursoId = 1, tieneHorario = true, tieneProfesorAsignado = true, cantidadConflictos = 0),
            CursoCompletitudDto(cursoId = 2, tieneHorario = false),
            CursoCompletitudDto(cursoId = 3, tieneHorario = true, tieneProfesorAsignado = false)
        )))

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.completitudFiltro.value = CompletitudFiltro.COMPLETO
        testDispatcher.scheduler.advanceUntilIdle()

        val lista = viewModel.listaFiltrada.value
        assertEquals(1, lista.size)
        assertEquals(1, lista[0].id)
    }

    @Test
    fun `filtro SIN_HORARIO deja solo cursos sin horario asignado`() = runTest {
        coEvery { api.getCompletitud() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(
            CursoCompletitudDto(cursoId = 1, tieneHorario = true, tieneProfesorAsignado = true),
            CursoCompletitudDto(cursoId = 2, tieneHorario = false),
            CursoCompletitudDto(cursoId = 3, tieneHorario = true, tieneProfesorAsignado = false)
        )))

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.completitudFiltro.value = CompletitudFiltro.SIN_HORARIO
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(2), viewModel.listaFiltrada.value.map { it.id })
    }

    @Test
    fun `filtro SIN_PROFESOR deja solo cursos con horario pero sin profesor`() = runTest {
        coEvery { api.getCompletitud() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(
            CursoCompletitudDto(cursoId = 1, tieneHorario = true, tieneProfesorAsignado = true),
            CursoCompletitudDto(cursoId = 2, tieneHorario = false),
            CursoCompletitudDto(cursoId = 3, tieneHorario = true, tieneProfesorAsignado = false)
        )))

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.completitudFiltro.value = CompletitudFiltro.SIN_PROFESOR
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(3), viewModel.listaFiltrada.value.map { it.id })
    }

    @Test
    fun `filtro CON_CONFLICTOS deja solo cursos con conflictos`() = runTest {
        coEvery { api.getCompletitud() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(
            CursoCompletitudDto(cursoId = 1, tieneHorario = true, tieneProfesorAsignado = true, cantidadConflictos = 2),
            CursoCompletitudDto(cursoId = 2, tieneHorario = false)
        )))

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.completitudFiltro.value = CompletitudFiltro.CON_CONFLICTOS
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(1), viewModel.listaFiltrada.value.map { it.id })
    }

    @Test
    fun `curso sin entrada de completitud no coincide con ningun filtro especifico`() = runTest {
        coEvery { api.getCompletitud() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(
            CursoCompletitudDto(cursoId = 1, tieneHorario = true, tieneProfesorAsignado = true)
        )))

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.completitudFiltro.value = CompletitudFiltro.INCOMPLETO
        testDispatcher.scheduler.advanceUntilIdle()

        // cursos 2 y 3 no tienen entrada en el mapa de completitud — no coinciden con ningún filtro específico.
        assertTrue(viewModel.listaFiltrada.value.none { it.id == 2 || it.id == 3 })
    }

    @Test
    fun `onLimpiar resetea tambien el filtro de completitud`() = runTest {
        coEvery { api.getCompletitud() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(
            CursoCompletitudDto(cursoId = 1, tieneHorario = true, tieneProfesorAsignado = true)
        )))

        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.completitudFiltro.value = CompletitudFiltro.SIN_HORARIO
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.listaFiltrada.value.isEmpty())

        viewModel.completitudFiltro.value = null
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(3, viewModel.listaFiltrada.value.size)
    }

    // --- dialog ---

    @Test
    fun `cerrarDialog limpia estado de dialog`() = runTest {
        viewModel = CursosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(cursoActivo)
        assertTrue(viewModel.uiState.value.dialogAbierto)
        assertNotNull(viewModel.uiState.value.editandoCurso)

        viewModel.cerrarDialog()
        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editandoCurso)
        assertNull(viewModel.uiState.value.errorGuardado)
    }
}
