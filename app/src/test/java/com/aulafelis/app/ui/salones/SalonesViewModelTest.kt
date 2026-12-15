/**
 * Tests para SalonesViewModel.
 *
 * Casos cubiertos:
 *   - Carga inicial: salones + grados en paralelo
 *   - puedeEditar: solo roles administrativos
 *   - sedeId: fallback a 1 si Sesion retorna -1
 *   - crear: éxito llama onExito y recarga lista; error HTTP setea errorGuardado
 *   - actualizar: éxito llama onExito y recarga; error HTTP setea errorGuardado
 *   - eliminar: optimistic update (remueve de lista local por salonId)
 *   - limpiarErrorGuardado: limpia sin alterar otros campos
 *   - cargarEstudiantesSalon: carga lista de estudiantes del salón
 *   - buscarEstudiantesSinSalon: busca estudiantes disponibles
 *   - agregarEstudiante: agrega y remueve de disponibles
 *   - transferirEstudiante: flujo normal y con confirmación (advertencias)
 *   - retirarEstudiante: flujo normal y con confirmación (advertencias)
 *   - limpiarAdvertencias / cerrarEstudiantes: limpieza de estado
 */
package com.aulafelis.app.ui.salones

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.SalonesApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.salones.AccionEstudianteSalonResponse
import com.aulafelis.app.data.network.dto.salones.EstudianteDisponibleDto
import com.aulafelis.app.data.network.dto.salones.GradoConSeccionesDto
import com.aulafelis.app.data.network.dto.salones.SalonEstudianteListDto
import com.aulafelis.app.data.network.dto.salones.SalonListDto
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
class SalonesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: SalonesApi
    private lateinit var horarioApi: HorarioApi
    private lateinit var sesion: Sesion
    private lateinit var viewModel: SalonesViewModel

    private val salon1 = SalonListDto(
        salonId = 1, gradoId = 5, grado = "5TO PRIMARIA", seccionId = 1,
        seccion = "A", sedeId = 1, sede = "Principal",
        nombreSalon = "5TO A", anio = 2026
    )
    private val salon2 = SalonListDto(
        salonId = 2, gradoId = 6, grado = "6TO PRIMARIA", seccionId = 1,
        seccion = "A", sedeId = 1, sede = "Principal",
        nombreSalon = "6TO A", anio = 2026
    )
    private val grado = GradoConSeccionesDto(id = 5, nombre = "5TO PRIMARIA")

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
        horarioApi = mockk(relaxed = true)
        sesion = mockk()
        every { sesion.getRol() } returns "Director"
        every { sesion.getSedeId() } returns 1
        coEvery { api.listar() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(salon1, salon2)))
        coEvery { api.getGrados() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(grado)))
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    // --- Carga inicial ---

    @Test
    fun `carga inicial trae salones y grados`() = runTest {
        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.salones.size)
        assertEquals(1, viewModel.uiState.value.grados.size)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `error HTTP en carga setea error`() = runTest {
        coEvery { api.listar() } returns RespuestaApi.error(500)

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    // --- puedeEditar ---

    @Test
    fun `puedeEditar true para Director`() {
        every { sesion.getRol() } returns "Director"
        viewModel = SalonesViewModel(api, horarioApi, sesion)
        assertTrue(viewModel.puedeEditar)
    }

    @Test
    fun `puedeEditar false para Profesor`() {
        every { sesion.getRol() } returns "Profesor"
        viewModel = SalonesViewModel(api, horarioApi, sesion)
        assertFalse(viewModel.puedeEditar)
    }

    // --- sedeId fallback ---

    @Test
    fun `sedeId retorna 1 cuando Sesion tiene -1`() {
        every { sesion.getSedeId() } returns -1
        viewModel = SalonesViewModel(api, horarioApi, sesion)
        assertEquals(1, viewModel.sedeId)
    }

    @Test
    fun `sedeId retorna valor real cuando esta configurado`() {
        every { sesion.getSedeId() } returns 3
        viewModel = SalonesViewModel(api, horarioApi, sesion)
        assertEquals(3, viewModel.sedeId)
    }

    // --- crear ---

    @Test
    fun `crear exitoso llama onExito y recarga lista`() = runTest {
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        var exitoCalled = false
        viewModel.crear(5, 1, 2026) { exitoCalled = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(exitoCalled)
        assertFalse(viewModel.uiState.value.guardando)
        assertNull(viewModel.uiState.value.errorGuardado)
        coVerify(exactly = 2) { api.listar() } // init + post-crear
    }

    @Test
    fun `crear error HTTP setea errorGuardado`() = runTest {
        coEvery { api.crear(any()) } returns RespuestaApi.error(409)

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(5, 1, 2026) {}
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
        assertFalse(viewModel.uiState.value.guardando)
    }

    // --- actualizar ---

    @Test
    fun `actualizar exitoso llama onExito y recarga`() = runTest {
        coEvery { api.actualizar(1, any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        var exitoCalled = false
        viewModel.actualizar(1, 5, 1, 2026) { exitoCalled = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(exitoCalled)
        assertFalse(viewModel.uiState.value.guardando)
        coVerify(exactly = 2) { api.listar() }
    }

    @Test
    fun `actualizar error HTTP setea errorGuardado`() = runTest {
        coEvery { api.actualizar(any(), any()) } returns
            RespuestaApi.error(409)

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.actualizar(1, 5, 1, 2026) {}
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    // --- eliminar ---

    @Test
    fun `eliminar remueve salon de lista local por salonId`() = runTest {
        coEvery { api.eliminar(1) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminar(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.salones.any { it.salonId == 1 })
        assertEquals(1, viewModel.uiState.value.salones.size)
        assertFalse(viewModel.uiState.value.guardando)
    }

    // --- limpiarErrorGuardado ---

    @Test
    fun `limpiarErrorGuardado limpia error sin alterar salones`() = runTest {
        coEvery { api.crear(any()) } returns RespuestaApi.error(500)

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.crear(5, 1, 2026) {}
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.errorGuardado)

        viewModel.limpiarErrorGuardado()

        assertNull(viewModel.uiState.value.errorGuardado)
        assertEquals(2, viewModel.uiState.value.salones.size) // no toca la lista
    }

    // --- cargarEstudiantesSalon ---

    private val estSalon1 = SalonEstudianteListDto(estudianteId = 10, dni = "12345678", nombreCompleto = "Ana García", estadoMatricula = "CURSANDO")
    private val estSalon2 = SalonEstudianteListDto(estudianteId = 11, dni = "87654321", nombreCompleto = "Carlos López", estadoMatricula = "CONFIRMADO")

    @Test
    fun `cargarEstudiantesSalon exitoso setea lista y salonSeleccionadoId`() = runTest {
        coEvery { api.listarEstudiantes(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(estSalon1, estSalon2)))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarEstudiantesSalon(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.estudiantesSalon.size)
        assertEquals(1, viewModel.uiState.value.salonSeleccionadoId)
        assertFalse(viewModel.uiState.value.cargandoEstudiantes)
    }

    @Test
    fun `cargarEstudiantesSalon error HTTP setea errorGuardado`() = runTest {
        coEvery { api.listarEstudiantes(1) } returns RespuestaApi.error(500)

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarEstudiantesSalon(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
        assertFalse(viewModel.uiState.value.cargandoEstudiantes)
    }

    // --- buscarEstudiantesSinSalon ---

    @Test
    fun `buscarEstudiantesSinSalon exitoso setea estudiantesDisponibles`() = runTest {
        val disp = EstudianteDisponibleDto(estudianteId = 20, dni = "11112222", nombreCompleto = "María Torres")
        coEvery { api.buscarEstudiantesSinSalon("mar") } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(disp)))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.buscarEstudiantesSinSalon("mar")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.estudiantesDisponibles.size)
        assertEquals("María Torres", viewModel.uiState.value.estudiantesDisponibles[0].nombreCompleto)
    }

    // --- agregarEstudiante ---

    @Test
    fun `agregarEstudiante exitoso remueve de disponibles y recarga`() = runTest {
        val disp = EstudianteDisponibleDto(estudianteId = 20, dni = "11112222", nombreCompleto = "María Torres")
        coEvery { api.agregarEstudiante(1, 20) } returns RespuestaApi.exito(ApiResponse<JsonElement>(success = true, data = JsonNull))
        coEvery { api.listarEstudiantes(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(estSalon1)))
        coEvery { api.buscarEstudiantesSinSalon(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(disp)))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarEstudiantesSalon(1)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.buscarEstudiantesSinSalon("mar")
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.estudiantesDisponibles.size)

        viewModel.agregarEstudiante(20)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.estudiantesDisponibles.size)
        assertNotNull(viewModel.uiState.value.mensajeExito)
        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun `agregarEstudiante sin salonSeleccionado no hace nada`() = runTest {
        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.agregarEstudiante(20)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { api.agregarEstudiante(any(), any()) }
    }

    // --- transferirEstudiante ---

    @Test
    fun `transferirEstudiante exitoso sin advertencias setea mensajeExito`() = runTest {
        val respOk = AccionEstudianteSalonResponse(ejecutado = true, requiereConfirmacion = false, advertencias = emptyList())
        coEvery { api.transferirEstudiante(1, 10, any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = respOk))
        coEvery { api.listarEstudiantes(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(estSalon2)))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cargarEstudiantesSalon(1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.transferirEstudiante(10, 2)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.mensajeExito)
        assertTrue(viewModel.uiState.value.advertenciasConfirmacion.isEmpty())
        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun `transferirEstudiante con advertencias setea advertenciasConfirmacion`() = runTest {
        val respAdv = AccionEstudianteSalonResponse(ejecutado = false, requiereConfirmacion = true, advertencias = listOf("Tiene calificaciones pendientes"))
        coEvery { api.transferirEstudiante(1, 10, any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = respAdv))
        coEvery { api.listarEstudiantes(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(estSalon1, estSalon2)))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cargarEstudiantesSalon(1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.transferirEstudiante(10, 2)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.advertenciasConfirmacion.size)
        assertEquals("Tiene calificaciones pendientes", viewModel.uiState.value.advertenciasConfirmacion[0])
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    // --- retirarEstudiante ---

    @Test
    fun `retirarEstudiante exitoso sin advertencias setea mensajeExito`() = runTest {
        val respOk = AccionEstudianteSalonResponse(ejecutado = true, requiereConfirmacion = false, advertencias = emptyList())
        coEvery { api.retirarEstudiante(1, 10, any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = respOk))
        coEvery { api.listarEstudiantes(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(estSalon2)))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cargarEstudiantesSalon(1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.retirarEstudiante(10, "Cambio de institución")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.mensajeExito)
        assertTrue(viewModel.uiState.value.advertenciasConfirmacion.isEmpty())
    }

    @Test
    fun `retirarEstudiante con advertencias setea advertenciasConfirmacion`() = runTest {
        val respAdv = AccionEstudianteSalonResponse(ejecutado = false, requiereConfirmacion = true, advertencias = listOf("Notas parciales sin cerrar"))
        coEvery { api.retirarEstudiante(1, 10, any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = respAdv))
        coEvery { api.listarEstudiantes(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(estSalon1)))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cargarEstudiantesSalon(1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.retirarEstudiante(10, "Viaje")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.advertenciasConfirmacion.size)
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `retirarEstudiante error HTTP setea errorGuardado`() = runTest {
        coEvery { api.retirarEstudiante(1, 10, any()) } returns RespuestaApi.error(400)
        coEvery { api.listarEstudiantes(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(estSalon1)))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cargarEstudiantesSalon(1)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.retirarEstudiante(10, "Motivo")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
        assertFalse(viewModel.uiState.value.guardando)
    }

    // --- limpiarAdvertencias / cerrarEstudiantes ---

    @Test
    fun `limpiarAdvertencias limpia lista de advertencias`() = runTest {
        val respAdv = AccionEstudianteSalonResponse(ejecutado = false, requiereConfirmacion = true, advertencias = listOf("Aviso"))
        coEvery { api.transferirEstudiante(1, 10, any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = respAdv))
        coEvery { api.listarEstudiantes(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(estSalon1)))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cargarEstudiantesSalon(1)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.transferirEstudiante(10, 2)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.advertenciasConfirmacion.isNotEmpty())

        viewModel.limpiarAdvertencias()

        assertTrue(viewModel.uiState.value.advertenciasConfirmacion.isEmpty())
    }

    @Test
    fun `cerrarEstudiantes resetea todo el estado de estudiantes`() = runTest {
        coEvery { api.listarEstudiantes(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(estSalon1)))

        viewModel = SalonesViewModel(api, horarioApi, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cargarEstudiantesSalon(1)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.salonSeleccionadoId)

        viewModel.cerrarEstudiantes()

        assertNull(viewModel.uiState.value.salonSeleccionadoId)
        assertTrue(viewModel.uiState.value.estudiantesSalon.isEmpty())
        assertTrue(viewModel.uiState.value.estudiantesDisponibles.isEmpty())
        assertTrue(viewModel.uiState.value.advertenciasConfirmacion.isEmpty())
    }
}
