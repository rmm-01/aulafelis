/**
 * Tests para PermisosSaludViewModel.
 *
 * Flujo de inicialización según rol:
 *   - Administrativo (Director/AA/Promotor/Coordinador): carga lista de salones
 *     para que el usuario elija. No pre-selecciona ninguno.
 *   - Profesor: detecta su salonId desde getHorarios() (primer horario con salonId != null).
 *     Si no tiene salón asignado, setea error — no deja la pantalla en estado indeterminado.
 *
 * crearSalida: guarda la salida del estudiante de la institución por motivo de salud.
 *   - Guard: si no hay salonSeleccionado, no llama la API (evita crash/404)
 *   - Tras éxito: recarga el resumen automáticamente para mostrar la nueva salida
 *
 * eliminarSalida: optimistic update — remueve del resumen local sin recargar
 *   la lista completa (misma estrategia que HorarioViewModel.eliminar).
 */
package com.aulafelis.app.ui.permisos

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.PermisosSaludApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.horario.HorarioItemDto
import com.aulafelis.app.data.network.dto.permisos.HealthPermissionSummaryDto
import com.aulafelis.app.data.network.dto.permisos.PermisoSaludSalidaListaDto
import com.aulafelis.app.data.network.dto.permisos.SalonParaSaludDto
import com.aulafelis.app.data.network.dto.permisos.StudentForHealthDto
import com.aulafelis.app.data.network.dto.permisos.SymptomDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import com.aulafelis.app.core.archivos.LectorArchivos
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
class PermisosSaludViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: PermisosSaludApi
    private lateinit var horarioApi: HorarioApi
    private lateinit var sesion: Sesion
    private val lectorArchivos: LectorArchivos = mockk(relaxed = true)
    private lateinit var viewModel: PermisosSaludViewModel

    private val sintomas = listOf(SymptomDto("FIEBRE", "Fiebre"), SymptomDto("TOS_GRIPE", "Tos"))
    private val salon = SalonParaSaludDto(id = 10, descripcion = "5TO A")
    private val estudiantes = listOf(
        StudentForHealthDto(id = 1, nombreCompleto = "Ana Pérez"),
        StudentForHealthDto(id = 2, nombreCompleto = "Carlos López")
    )
    private val resumen = HealthPermissionSummaryDto()
    private val permiso = PermisoSaludSalidaListaDto(
        id = 99, estudianteId = 1, estudianteNombre = "Ana Pérez",
        fecha = "2026-05-13", horaSalida = "10:00", profesorNombre = "Juan"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk(relaxed = true)
        horarioApi = mockk()
        sesion = mockk()
        every { sesion.getRol() } returns "Profesor"
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    // --- inicializar por rol ---

    @Test
    fun `admin carga lista de salones y sintomas`() = runTest {
        every { sesion.getRol() } returns "Director"
        coEvery { api.getSintomas() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = sintomas))
        coEvery { api.getSalones() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(salon)))

        viewModel = PermisosSaludViewModel(api, horarioApi, sesion, lectorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.salones.size)
        assertEquals(2, state.sintomas.size)
        assertNull(state.salonSeleccionado)
    }

    @Test
    fun `profesor obtiene salonId de horarios y carga datos del salon`() = runTest {
        val horarioDto = HorarioItemDto(
            id = 1, cursoNombre = "Matemáticas", diaSemana = 2,
            horaInicio = "08:00", horaFin = "09:00", salonId = 10
        )
        coEvery { api.getSintomas() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = sintomas))
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto)))
        coEvery { api.getEstudiantes(10) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = estudiantes))
        coEvery { api.getResumen(10) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = resumen))

        viewModel = PermisosSaludViewModel(api, horarioApi, sesion, lectorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNotNull(state.salonSeleccionado)
        assertEquals(10, state.salonSeleccionado!!.id)
        assertEquals(2, state.estudiantes.size)
    }

    @Test
    fun `profesor sin salon asignado setea error`() = runTest {
        coEvery { api.getSintomas() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { horarioApi.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        viewModel = PermisosSaludViewModel(api, horarioApi, sesion, lectorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    // --- esAdministrativo ---

    @Test
    fun `esAdministrativo true para Director`() {
        every { sesion.getRol() } returns "Director"
        coEvery { api.getSintomas() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getSalones() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        viewModel = PermisosSaludViewModel(api, horarioApi, sesion, lectorArchivos)
        assertTrue(viewModel.esAdministrativo)
    }

    @Test
    fun `esAdministrativo false para Profesor`() {
        every { sesion.getRol() } returns "Profesor"
        coEvery { api.getSintomas() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { horarioApi.getHorarios() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        viewModel = PermisosSaludViewModel(api, horarioApi, sesion, lectorArchivos)
        assertFalse(viewModel.esAdministrativo)
    }

    // --- seleccionarSalon ---

    @Test
    fun `seleccionarSalon carga estudiantes y resumen`() = runTest {
        every { sesion.getRol() } returns "Director"
        coEvery { api.getSintomas() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getSalones() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(salon)))
        coEvery { api.getEstudiantes(10) } returns RespuestaApi.exito(ApiResponse(success = true, data = estudiantes))
        coEvery { api.getResumen(10) } returns RespuestaApi.exito(ApiResponse(success = true, data = resumen))

        viewModel = PermisosSaludViewModel(api, horarioApi, sesion, lectorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.seleccionarSalon(salon)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(salon, viewModel.uiState.value.salonSeleccionado)
        assertEquals(2, viewModel.uiState.value.estudiantes.size)
        assertNotNull(viewModel.uiState.value.resumen)
    }

    // --- crearSalida ---

    @Test
    fun `crearSalida exitoso llama onExito y recarga resumen`() = runTest {
        every { sesion.getRol() } returns "Director"
        coEvery { api.getSintomas() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getSalones() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(salon)))
        coEvery { api.getEstudiantes(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getResumen(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = resumen))
        coEvery { api.crearSalida(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = permiso))

        viewModel = PermisosSaludViewModel(api, horarioApi, sesion, lectorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarSalon(salon)
        testDispatcher.scheduler.advanceUntilIdle()

        var exitoCalled = false
        viewModel.crearSalida(1, listOf("FIEBRE"), null, null) { exitoCalled = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(exitoCalled)
        assertFalse(viewModel.uiState.value.guardando)
        assertNull(viewModel.uiState.value.errorGuardado)
        coVerify(atLeast = 2) { api.getResumen(10) }
    }

    @Test
    fun `crearSalida sin salon seleccionado no llama API`() = runTest {
        every { sesion.getRol() } returns "Director"
        coEvery { api.getSintomas() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getSalones() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))

        viewModel = PermisosSaludViewModel(api, horarioApi, sesion, lectorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearSalida(1, listOf("FIEBRE"), null, null) {}
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { api.crearSalida(any()) }
    }

    @Test
    fun `crearSalida error HTTP setea errorGuardado`() = runTest {
        every { sesion.getRol() } returns "Director"
        coEvery { api.getSintomas() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getSalones() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(salon)))
        coEvery { api.getEstudiantes(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getResumen(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = resumen))
        coEvery { api.crearSalida(any()) } returns
            RespuestaApi.error(400)

        viewModel = PermisosSaludViewModel(api, horarioApi, sesion, lectorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarSalon(salon)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearSalida(1, listOf("FIEBRE"), null, null) {}
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
        assertFalse(viewModel.uiState.value.guardando)
    }

    // --- eliminarSalida ---

    @Test
    fun `eliminarSalida remueve permiso del resumen sin llamar API extra`() = runTest {
        every { sesion.getRol() } returns "Director"
        val resumenConPermiso = HealthPermissionSummaryDto(permisosSalida = listOf(permiso))
        coEvery { api.getSintomas() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getSalones() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(salon)))
        coEvery { api.getEstudiantes(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getResumen(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = resumenConPermiso))
        coEvery { api.eliminarSalida(99) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))

        viewModel = PermisosSaludViewModel(api, horarioApi, sesion, lectorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarSalon(salon)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminarSalida(99)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.resumen!!.permisosSalida.isEmpty())
    }

    // --- limpiarErrorGuardado ---

    @Test
    fun `limpiarErrorGuardado setea errorGuardado a null`() = runTest {
        every { sesion.getRol() } returns "Director"
        coEvery { api.getSintomas() } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getSalones() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(salon)))
        coEvery { api.getEstudiantes(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = emptyList()))
        coEvery { api.getResumen(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = resumen))
        coEvery { api.crearSalida(any()) } returns RespuestaApi.error(500)

        viewModel = PermisosSaludViewModel(api, horarioApi, sesion, lectorArchivos)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.seleccionarSalon(salon)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.crearSalida(1, listOf("FIEBRE"), null, null) {}
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorGuardado)

        viewModel.limpiarErrorGuardado()
        assertNull(viewModel.uiState.value.errorGuardado)
    }
}
