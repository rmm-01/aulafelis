/**
 * Tests para CalificacionesViewModel.
 *
 * Carga diferenciada por rol:
 *   - Estudiante: getMisNotas() → vista personal de evaluaciones y promedios
 *   - Profesor: getHorarios() → deduplica por (salonId, cursoId) para listar sus cursos
 *   - Apoderado/otros: solo mensajeRol (placeholder — pendiente implementación)
 *
 * Deduplicación de cursos del Profesor:
 *   Un profesor puede tener múltiples horarios para el mismo (salón, curso) — ej. Lunes
 *   y Miércoles. Se deduplica por Pair(salonId, cursoId) para mostrar un solo ítem.
 *   También se filtran horarios sin salonId o sin cursoId (incompletos).
 *
 * guardarNotas / actualizarNota: tras éxito recarga salonNotas para reflejar cambios
 * sin que el usuario tenga que refrescar manualmente.
 */
package com.aulafelis.app.ui.calificaciones

import com.aulafelis.app.data.network.dto.calificaciones.CalificacionConNotasDto
import com.aulafelis.app.data.network.dto.calificaciones.ImpactoCambioTipoDto
import com.aulafelis.app.data.network.dto.calificaciones.CambiarTipoCalificacionDto
import com.aulafelis.app.core.session.SesionEfectiva
import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.api.CalificacionesApi
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.dto.asistencia.HijoApoderadoDto
import com.aulafelis.app.data.network.dto.calificaciones.CalificacionConMiNotaDto
import com.aulafelis.app.data.network.dto.calificaciones.EstudianteMisNotasDto
import com.aulafelis.app.data.network.dto.calificaciones.NotaEntradaDto
import com.aulafelis.app.data.network.dto.calificaciones.SalonNotasResumenDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.horario.HorarioItemDto
import com.aulafelis.app.data.repository.CalificacionOfflineRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import com.aulafelis.app.core.archivos.VisorArchivos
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

@OptIn(ExperimentalCoroutinesApi::class)
class CalificacionesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: CalificacionesApi
    private lateinit var horarioApi: HorarioApi
    private lateinit var asistenciaApi: AsistenciaApi
    private lateinit var sesionEfectiva: SesionEfectiva
    private lateinit var calificacionRepo: CalificacionOfflineRepository
    private val visorArchivos: VisorArchivos = mockk(relaxed = true)
    private lateinit var viewModel: CalificacionesViewModel

    private val misNotas = EstudianteMisNotasDto(
        cursoContenidoId = 1, cursoNombre = "Matemáticas", salonDescripcion = "5TO A"
    )

    private val salonNotas = SalonNotasResumenDto(
        salonId = 10, cursoNombre = "Matemáticas"
    )

    private val horarioDto = HorarioItemDto(
        id = 1, cursoNombre = "Matemáticas", diaSemana = 2,
        horaInicio = "08:00", horaFin = "09:00", salonId = 10, cursoId = 5,
        grado = "5TO", seccion = "A"
    )

    private val cursoItem = CursoProfesorItem(
        salonId = 10, cursoId = 5, cursoNombre = "Matemáticas", grado = "5TO", seccion = "A"
    )

    // --- Fixtures simulador de notas ---

    private val evalExamen = CalificacionConMiNotaDto(
        id = 100, cursoContenidoId = 1, semanaId = 1, numeroSemana = 1,
        titulo = "Examen 1", peso = 0.6, fechaEvaluacion = "2026-03-01", tipo = "Examen", nota = 10.0
    )
    private val evalTarea = CalificacionConMiNotaDto(
        id = 101, cursoContenidoId = 1, semanaId = 2, numeroSemana = 2,
        titulo = "Tarea 1", peso = 0.4, fechaEvaluacion = "2026-03-08", tipo = "Tarea", nota = 15.0
    )
    private val cursoConEvaluaciones = EstudianteMisNotasDto(
        cursoContenidoId = 1, cursoNombre = "Matemáticas", salonDescripcion = "5TO A",
        evaluaciones = listOf(evalExamen, evalTarea)
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
        horarioApi = mockk()
        asistenciaApi = mockk()
        sesionEfectiva = mockk()
        calificacionRepo = mockk()
        every { sesionEfectiva.rol() } returns "Profesor"
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    // --- Roles ---

    @Test
    fun `estudiante carga misNotas`() = runTest {
        every { sesionEfectiva.rol() } returns "Estudiante"
        coEvery { calificacionRepo.getMisNotas() } returns Result.success(listOf(misNotas))

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.misNotas.size)
        assertEquals("Matemáticas", viewModel.uiState.value.misNotas.first().cursoNombre)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `profesor carga cursos deduplicados por salonId+cursoId`() = runTest {
        val duplicado = horarioDto.copy(id = 2) // mismo salonId+cursoId
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto, duplicado)))

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.cursosProfesor.size)
        assertEquals(10, viewModel.uiState.value.cursosProfesor.first().salonId)
    }

    @Test
    fun `profesor filtra horarios sin salonId o cursoId`() = runTest {
        val sinSalon = horarioDto.copy(id = 3, salonId = null)
        val sinCurso = horarioDto.copy(id = 4, cursoId = null)
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto, sinSalon, sinCurso)))

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.cursosProfesor.size)
    }

    @Test
    fun `apoderado carga lista de hijos`() = runTest {
        every { sesionEfectiva.rol() } returns "Apoderado"
        val hijos = listOf(
            HijoApoderadoDto(estudianteId = 1, nombreCompleto = "Juan Pérez", grado = "3RO", seccion = "A"),
            HijoApoderadoDto(estudianteId = 2, nombreCompleto = "Ana Pérez", grado = "5TO", seccion = "B")
        )
        coEvery { asistenciaApi.getHijosApoderado() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = hijos))

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.hijos.size)
        assertNull(viewModel.uiState.value.hijoSeleccionado)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `apoderado seleccionar hijo muestra placeholder notas`() = runTest {
        every { sesionEfectiva.rol() } returns "Apoderado"
        val hijo = HijoApoderadoDto(estudianteId = 1, nombreCompleto = "Juan Pérez", grado = "3RO", seccion = "A")
        coEvery { asistenciaApi.getHijosApoderado() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(hijo)))

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarHijo(hijo)

        assertEquals(hijo, viewModel.uiState.value.hijoSeleccionado)
        assertNotNull(viewModel.uiState.value.mensajeRol)
        assertTrue(viewModel.uiState.value.mensajeRol!!.contains("Juan Pérez"))
    }

    @Test
    fun `apoderado volver a hijos limpia seleccion`() = runTest {
        every { sesionEfectiva.rol() } returns "Apoderado"
        val hijo = HijoApoderadoDto(estudianteId = 1, nombreCompleto = "Juan Pérez", grado = "3RO", seccion = "A")
        coEvery { asistenciaApi.getHijosApoderado() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(hijo)))

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarHijo(hijo)
        viewModel.volverAHijos()

        assertNull(viewModel.uiState.value.hijoSeleccionado)
        assertNull(viewModel.uiState.value.mensajeRol)
        assertTrue(viewModel.uiState.value.hijos.isNotEmpty())
    }

    @Test
    fun `apoderado error HTTP al cargar hijos setea error`() = runTest {
        every { sesionEfectiva.rol() } returns "Apoderado"
        coEvery { asistenciaApi.getHijosApoderado() } returns
            RespuestaApi.error(500)

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.hijos.isEmpty())
    }

    @Test
    fun `rol desconocido muestra mensajeRol`() = runTest {
        every { sesionEfectiva.rol() } returns "Director"

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.mensajeRol)
    }

    // --- seleccionarCurso ---

    @Test
    fun `seleccionarCurso carga notas del salon`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto)))
        coEvery { api.getNotasSalon(10, 5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = salonNotas))

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarCurso(cursoItem)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(cursoItem, viewModel.uiState.value.cursoSeleccionado)
        assertNotNull(viewModel.uiState.value.salonNotas)
        assertEquals("Matemáticas", viewModel.uiState.value.salonNotas!!.cursoNombre)
    }

    @Test
    fun `seleccionarCurso error HTTP setea error`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto)))
        coEvery { api.getNotasSalon(any(), any()) } returns
            RespuestaApi.error(404)

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarCurso(cursoItem)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    // --- volverALista ---

    @Test
    fun `volverALista limpia curso y notas`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto)))
        coEvery { api.getNotasSalon(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = salonNotas))

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarCurso(cursoItem)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.volverALista()

        assertNull(viewModel.uiState.value.cursoSeleccionado)
        assertNull(viewModel.uiState.value.salonNotas)
        assertNull(viewModel.uiState.value.error)
    }

    // --- guardarNotas ---

    @Test
    fun `guardarNotas exitoso recarga salonNotas`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto)))
        coEvery { api.getNotasSalon(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = salonNotas))
        coEvery { api.calificarLote(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = Unit))

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarCurso(cursoItem)
        testDispatcher.scheduler.advanceUntilIdle()

        val notas = listOf(NotaEntradaDto(estudianteId = 1, nota = 15.0))
        viewModel.guardarNotas(1, notas)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
        assertNull(viewModel.uiState.value.errorGuardado)
        coVerify(exactly = 2) { api.getNotasSalon(10, 5) } // seleccionar + post-guardar
    }

    @Test
    fun `guardarNotas error HTTP setea errorGuardado`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto)))
        coEvery { api.getNotasSalon(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = salonNotas))
        coEvery { api.calificarLote(any(), any()) } returns
            RespuestaApi.error(400)

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarCurso(cursoItem)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.guardarNotas(1, emptyList())
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
        assertFalse(viewModel.uiState.value.guardando)
    }

    // --- actualizarNota ---

    @Test
    fun `actualizarNota exitoso recarga salonNotas`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto)))
        coEvery { api.getNotasSalon(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = salonNotas))
        coEvery { api.actualizarNota(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = Unit))

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarCurso(cursoItem)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.actualizarNota(notaId = 5, nota = 18.0, observacion = null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
        assertNull(viewModel.uiState.value.errorGuardado)
    }

    // --- Simulador de notas ---

    @Test
    fun `abrirSimulador inicializa notasSimuladas con las notas actuales`() = runTest {
        every { sesionEfectiva.rol() } returns "Estudiante"
        coEvery { calificacionRepo.getMisNotas() } returns Result.success(listOf(cursoConEvaluaciones))
        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirSimulador(cursoConEvaluaciones)

        assertEquals(cursoConEvaluaciones, viewModel.uiState.value.simuladorCurso)
        assertEquals(10.0, viewModel.uiState.value.notasSimuladas[100])
        assertEquals(15.0, viewModel.uiState.value.notasSimuladas[101])
        // INV-C04: 10*0.6 + 15*0.4 = 12.0
        assertEquals(12.0, viewModel.uiState.value.promedioSimulado)
    }

    @Test
    fun `actualizarNotaSimulada recalcula el promedio ponderado`() = runTest {
        every { sesionEfectiva.rol() } returns "Estudiante"
        coEvery { calificacionRepo.getMisNotas() } returns Result.success(listOf(cursoConEvaluaciones))
        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirSimulador(cursoConEvaluaciones)

        viewModel.actualizarNotaSimulada(100, 20.0)

        // INV-C04: 20*0.6 + 15*0.4 = 18.0
        assertEquals(18.0, viewModel.uiState.value.promedioSimulado)
    }

    @Test
    fun `resetearSimulacion vuelve a las notas originales`() = runTest {
        every { sesionEfectiva.rol() } returns "Estudiante"
        coEvery { calificacionRepo.getMisNotas() } returns Result.success(listOf(cursoConEvaluaciones))
        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirSimulador(cursoConEvaluaciones)
        viewModel.actualizarNotaSimulada(100, 20.0)

        viewModel.resetearSimulacion()

        assertEquals(10.0, viewModel.uiState.value.notasSimuladas[100])
        assertEquals(12.0, viewModel.uiState.value.promedioSimulado)
    }

    @Test
    fun `cerrarSimulador limpia el estado`() = runTest {
        every { sesionEfectiva.rol() } returns "Estudiante"
        coEvery { calificacionRepo.getMisNotas() } returns Result.success(listOf(cursoConEvaluaciones))
        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirSimulador(cursoConEvaluaciones)

        viewModel.cerrarSimulador()

        assertNull(viewModel.uiState.value.simuladorCurso)
        assertTrue(viewModel.uiState.value.notasSimuladas.isEmpty())
        assertNull(viewModel.uiState.value.promedioSimulado)
    }

    @Test
    fun `notas sin calificar no participan en el promedio simulado`() = runTest {
        val evalSinNota = evalExamen.copy(id = 102, nota = null)
        val curso = cursoConEvaluaciones.copy(evaluaciones = listOf(evalSinNota, evalTarea))
        every { sesionEfectiva.rol() } returns "Estudiante"
        coEvery { calificacionRepo.getMisNotas() } returns Result.success(listOf(curso))
        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirSimulador(curso)

        // INV-C04: sum(nota*peso) sin normalizar — 15.0 * 0.4 = 6.0
        assertEquals(6.0, viewModel.uiState.value.promedioSimulado)
    }

    // ─── Cambio de modalidad con impacto ─────────────────────────────────────

    @Test
    fun `cambio de modalidad muestra el impacto antes de confirmar y solo cambia al confirmar`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        val eval = CalificacionConNotasDto(
            id = 9, cursoContenidoId = 1, semanaId = 1, numeroSemana = 2, titulo = "Expo", peso = 0.2,
            fechaEvaluacion = "2026-11-01", tipo = "Exposicion", esGrupal = true
        )
        coEvery { api.getImpactoCambioTipo(9, false) } returns RespuestaApi.exito(ApiResponse(success = true, data =
            ImpactoCambioTipoDto(esGrupalDestino = false, notasConservadas = 12, gruposQueDejanDeExistir = 3)))
        coEvery { api.cambiarTipo(any(), any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))

        viewModel = CalificacionesViewModel(api, horarioApi, asistenciaApi, sesionEfectiva, calificacionRepo, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.previsualizarCambioModalidad(eval)
        testDispatcher.scheduler.advanceUntilIdle()

        val cambio = viewModel.uiState.value.cambioModalidad!!
        assertEquals(listOf("12 notas se conservan", "3 grupos dejan de existir"), resumenImpacto(cambio.impacto!!))
        coVerify(exactly = 0) { api.cambiarTipo(any(), any()) }

        viewModel.confirmarCambioModalidad()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { api.cambiarTipo(9, CambiarTipoCalificacionDto(esGrupal = false)) }
        assertNull(viewModel.uiState.value.cambioModalidad)
    }
}
