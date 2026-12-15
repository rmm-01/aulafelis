/**
 * Tests para HorarioViewModel.
 *
 * INV CRÍTICO — fixDayOfWeek: la BD almacena Sunday=7, Android espera Sunday=0.
 * Si este mapeo se rompe, todos los horarios del domingo aparecen en día incorrecto.
 * Los tests `diaSemana 7 → 0` y `1 a 6 no cambia` protegen esta invariante.
 *
 * Otros casos cubiertos:
 *   - Agrupación por día y orden ascendente por horaInicio
 *   - Rol Estudiante llama getMisHorarios (endpoint diferente al general)
 *   - puedeEditar: solo roles administrativos pueden crear/editar/eliminar
 *   - eliminar: remueve del mapa local sin recargar la API (optimistic update)
 *   - crear con error 409: conflicto de horario superpuesto
 */
package com.aulafelis.app.ui.horario

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.CursosApi
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.SalonesApi
import com.aulafelis.app.data.network.api.VideoconferenciaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.horario.EstudianteHorarioItemDto
import com.aulafelis.app.data.network.dto.horario.HorarioItemDto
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
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

@OptIn(ExperimentalCoroutinesApi::class)
class HorarioViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var horarioApi: HorarioApi
    private lateinit var salonesApi: SalonesApi
    private lateinit var cursosApi: CursosApi
    private lateinit var videoApi: VideoconferenciaApi
    private lateinit var sesion: Sesion
    private val visorArchivos: VisorArchivos = mockk(relaxed = true)
    private lateinit var viewModel: HorarioViewModel

    // Helpers para crear DTOs de prueba
    private fun horarioDto(id: Int, diaSemana: Int, horaInicio: String = "08:00") = HorarioItemDto(
        id = id, cursoNombre = "Matemáticas", diaSemana = diaSemana,
        horaInicio = horaInicio, horaFin = "09:00"
    )

    private fun estudianteHorarioDto(id: Int, diaSemana: Int, horaInicio: String = "08:00") =
        EstudianteHorarioItemDto(
            id = id, cursoNombre = "Lenguaje",
            diaSemana = diaSemana, horaInicio = horaInicio, horaFin = "09:00"
        )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        horarioApi = mockk()
        salonesApi = mockk(relaxed = true)
        cursosApi = mockk(relaxed = true)
        videoApi = mockk(relaxed = true)
        sesion = mockk()
        every { sesion.getRol() } returns "Profesor"
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    // --- fixDayOfWeek: INV crítico ---

    @Test
    fun `diaSemana 7 (Sunday BD) se convierte a 0`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto(1, diaSemana = 7))))

        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val items = viewModel.uiState.value.horarioPorDia.values.flatten()
        assertEquals(0, items.first().diaSemana)
    }

    @Test
    fun `diaSemana 1 a 6 no cambia`() = runTest {
        val dtos = (1..6).map { horarioDto(it, diaSemana = it) }
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = dtos))

        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val dias = viewModel.uiState.value.horarioPorDia.keys.sorted()
        assertEquals(listOf(1, 2, 3, 4, 5, 6), dias)
    }

    // --- Agrupación y orden ---

    @Test
    fun `horarios se agrupan por dia y ordenan por horaInicio`() = runTest {
        val dtos = listOf(
            horarioDto(1, diaSemana = 2, horaInicio = "10:00"),
            horarioDto(2, diaSemana = 2, horaInicio = "08:00"),
            horarioDto(3, diaSemana = 3, horaInicio = "09:00")
        )
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = dtos))

        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val lunes = viewModel.uiState.value.horarioPorDia[2]!!
        assertEquals("08:00", lunes[0].horaInicio)
        assertEquals("10:00", lunes[1].horaInicio)
        assertEquals(1, viewModel.uiState.value.horarioPorDia[3]!!.size)
    }

    // --- Rol Estudiante ---

    @Test
    fun `estudiante llama getMisHorarios y aplica fixDayOfWeek`() = runTest {
        every { sesion.getRol() } returns "Estudiante"
        coEvery { horarioApi.getMisHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(
                estudianteHorarioDto(1, diaSemana = 7) // Sunday=7 → debe quedar 0
            )))

        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { horarioApi.getMisHorarios() }
        coVerify(exactly = 0) { horarioApi.getHorarios() }
        val items = viewModel.uiState.value.horarioPorDia.values.flatten()
        assertEquals(0, items.first().diaSemana)
    }

    // --- puedeEditar ---

    @Test
    fun `puedeEditar es true para Director`() {
        every { sesion.getRol() } returns "Director"
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        assertTrue(viewModel.puedeEditar)
    }

    @Test
    fun `puedeEditar es false para Profesor`() {
        every { sesion.getRol() } returns "Profesor"
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        assertFalse(viewModel.puedeEditar)
    }

    @Test
    fun `puedeEditar es false para Estudiante`() {
        every { sesion.getRol() } returns "Estudiante"
        coEvery { horarioApi.getMisHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        assertFalse(viewModel.puedeEditar)
    }

    // --- seleccionarDia ---

    @Test
    fun `seleccionarDia actualiza diaSeleccionado`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarDia(3)
        assertEquals(3, viewModel.uiState.value.diaSeleccionado)
    }

    // --- crear ---

    @Test
    fun `crear exitoso llama onExito y recarga`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { horarioApi.crear(any()) } returns
            RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))

        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        var exitoCalled = false
        viewModel.crear(2, "08:00", "09:00", 1, 1) { exitoCalled = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(exitoCalled)
        assertFalse(viewModel.uiState.value.guardando)
        assertNull(viewModel.uiState.value.errorGuardado)
        coVerify(exactly = 2) { horarioApi.getHorarios() } // init + recarga post-crear
    }

    @Test
    fun `crear con error HTTP setea errorGuardado`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { horarioApi.crear(any()) } returns
            RespuestaApi.error(409)

        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        var exitoCalled = false
        viewModel.crear(2, "08:00", "09:00", 1, 1) { exitoCalled = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(exitoCalled)
        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    // --- eliminar ---

    @Test
    fun `eliminar exitoso remueve item del mapa sin recargar API`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(
                horarioDto(1, diaSemana = 2),
                horarioDto(2, diaSemana = 2)
            )))
        coEvery { horarioApi.eliminar(1) } returns
            RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))

        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        val lunes = viewModel.uiState.value.horarioPorDia[2]!!
        assertEquals(1, lunes.size)
        assertEquals(2, lunes.first().id)
        coVerify(exactly = 1) { horarioApi.getHorarios() } // solo init, no recarga
    }

    @Test
    fun `eliminar ultimo item del dia elimina el dia del mapa`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto(1, diaSemana = 2))))
        coEvery { horarioApi.eliminar(1) } returns
            RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))

        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.horarioPorDia.containsKey(2))
    }

    // --- limpiarErrorGuardado ---

    @Test
    fun `limpiarErrorGuardado setea errorGuardado a null`() = runTest {
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { horarioApi.crear(any()) } returns
            RespuestaApi.error(500)

        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.crear(2, "08:00", "09:00", 1, 1) {}
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorGuardado)

        viewModel.limpiarErrorGuardado()
        assertNull(viewModel.uiState.value.errorGuardado)
    }

    // --- estadisticasAdmin: panel de KPIs para Director/Admin ---

    @Test
    fun `estadisticasAdmin es null sin horarios cargados`() = runTest {
        every { sesion.getRol() } returns "Director"
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.estadisticasAdmin)
    }

    @Test
    fun `estadisticasAdmin calcula los 5 KPIs`() = runTest {
        every { sesion.getRol() } returns "Director"
        coEvery { horarioApi.getHorarios() } returns RespuestaApi.exito(
            ApiResponse(
                success = true,
                data = listOf(
                    // Completo: activo, con profesor, con estudiantes, sin conflicto
                    HorarioItemDto(
                        id = 1, cursoNombre = "Matemáticas", profesorNombre = "Ana", diaSemana = 1,
                        horaInicio = "08:00", horaFin = "09:00", estado = true, cantidadEstudiantes = 20,
                        validationStatus = "valid"
                    ),
                    // Inactivo, sin profesor, sin estudiantes
                    HorarioItemDto(
                        id = 2, cursoNombre = "Ciencias", profesorNombre = null, diaSemana = 1,
                        horaInicio = "09:00", horaFin = "10:00", estado = false, cantidadEstudiantes = 0,
                        validationStatus = "incomplete"
                    ),
                    // Con conflicto
                    HorarioItemDto(
                        id = 3, cursoNombre = "Arte", profesorNombre = "Luis", diaSemana = 2,
                        horaInicio = "08:00", horaFin = "09:00", estado = true, cantidadEstudiantes = 15,
                        validationStatus = "conflict"
                    ),
                    // Conflicto + sin profesor
                    HorarioItemDto(
                        id = 4, cursoNombre = "Música", profesorNombre = null, diaSemana = 2,
                        horaInicio = "09:00", horaFin = "10:00", estado = true, cantidadEstudiantes = 10,
                        validationStatus = "conflict_incomplete"
                    ),
                )
            )
        )

        viewModel = HorarioViewModel(horarioApi, salonesApi, cursosApi, videoApi, sesion, visorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val stats = viewModel.uiState.value.estadisticasAdmin
        assertNotNull(stats)
        assertEquals(4, stats!!.totalHorarios)
        assertEquals(3, stats.horariosActivos)
        assertEquals(2, stats.horariosSinProfesor)
        assertEquals(1, stats.horariosSinEstudiantes)
        assertEquals(2, stats.horariosConConflicto)
    }
}
