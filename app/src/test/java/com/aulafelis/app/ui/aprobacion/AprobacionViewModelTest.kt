package com.aulafelis.app.ui.aprobacion

import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.AprobacionApi
import com.aulafelis.app.data.network.api.PeriodoAcademicoApi
import com.aulafelis.app.data.network.dto.aprobacion.AprobacionEstudianteListDto
import com.aulafelis.app.data.network.dto.aprobacion.BatchCommandResultDto
import com.aulafelis.app.data.network.dto.aprobacion.EstadoAprobacion
import com.aulafelis.app.data.network.dto.aprobacion.SalonAprobacionListDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.configuracion.PeriodoAcademicoDto
import com.aulafelis.app.domain.repository.PermisosRepository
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
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AprobacionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: AprobacionApi
    private lateinit var periodoApi: PeriodoAcademicoApi
    private lateinit var sesion: Sesion
    private lateinit var permisos: PermisosRepository
    private lateinit var viewModel: AprobacionViewModel

    private fun <T> ok(data: T) = RespuestaApi.exito(ApiResponse(success = true, data = data))

    private val salones = listOf(
        SalonAprobacionListDto(id = 2, grado = "1ro Sec", gradoOrden = 10, seccion = "B", totalEstudiantes = 30, aprobados = 28, desaprobados = 1, pendientes = 1),
        SalonAprobacionListDto(id = 1, grado = "3ro Prim", gradoOrden = 6, seccion = "A", totalEstudiantes = 25, aprobados = 20, desaprobados = 3, pendientes = 2),
        SalonAprobacionListDto(id = 3, grado = "4ro Prim", gradoOrden = 7, seccion = "A", totalEstudiantes = 0)
    )

    private fun periodo(id: Int, nivel: String, cerrado: Boolean, anio: Int = 2026) =
        PeriodoAcademicoDto(id = id, nombre = "$nivel $anio", nivel = nivel, anio = anio, orden = 1, estadoCierre = if (cerrado) "CERRADO" else "ABIERTO")

    private val estudiantes = listOf(
        AprobacionEstudianteListDto(estudianteId = 10, estudianteNombre = "Ana", salonId = 1, estado = "PENDIENTE", promedioFinal = 15.0),
        AprobacionEstudianteListDto(estudianteId = 11, estudianteNombre = "Beto", salonId = 1, estado = "APROBADO", promedioFinal = 17.0),
        AprobacionEstudianteListDto(estudianteId = 12, estudianteNombre = "Carla", salonId = 1, estado = "", promedioFinal = 11.0)
    )

    @Before fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk(relaxed = true)
        periodoApi = mockk()
        sesion = mockk()
        permisos = mockk()
        every { sesion.getRol() } returns "Profesor"
        every { permisos.tieneCapability("APROBACION_MANAGE") } returns true
        coEvery { api.getSalonesProfesor(any()) } returns ok(salones)
        coEvery { api.getEstudiantesSalon(1, any()) } returns ok(estudiantes)
        coEvery { periodoApi.listarPorAnio(any()) } returns ok(listOf(periodo(7, "Primaria", cerrado = true), periodo(8, "Secundaria", cerrado = false)))
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    private fun crear(): AprobacionViewModel {
        viewModel = AprobacionViewModel(api, periodoApi, sesion, permisos)
        testDispatcher.scheduler.advanceUntilIdle()
        return viewModel
    }

    private fun abrirSalon1() {
        viewModel.seleccionarSalon(viewModel.uiState.value.salones.first { it.id == 1 })
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @Test fun `carga salones del anio, sin vacios, ordenados y con resumen`() = runTest {
        crear()
        val s = viewModel.uiState.value
        assertEquals(listOf(1, 2), s.salones.map { it.id })
        assertEquals(ResumenAprobacion(salones = 2, estudiantes = 55, aprobados = 48, desaprobados = 4, pendientes = 3), s.resumen)
        coVerify { api.getSalonesProfesor(s.anio) }
    }

    @Test fun `cargar salones HTTP error`() = runTest {
        coEvery { api.getSalonesProfesor(any()) } returns RespuestaApi.error(500)
        crear()
        assertNotNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test fun `al abrir un salon pide los estudiantes con el periodo de su nivel`() = runTest {
        crear(); abrirSalon1()
        coVerify { api.getEstudiantesSalon(1, 7) }
        assertEquals(7, viewModel.uiState.value.periodoActual?.id)
        assertEquals(3, viewModel.uiState.value.estudiantes.size)
    }

    @Test fun `sin periodo del nivel avisa y no llama al backend`() = runTest {
        coEvery { periodoApi.listarPorAnio(any()) } returns ok(emptyList())
        crear(); abrirSalon1()
        assertTrue(viewModel.uiState.value.errorEstudiantes!!.contains("Primaria"))
        coVerify(exactly = 0) { api.getEstudiantesSalon(any(), any()) }
    }

    @Test fun `aprobar envia el estado en mayusculas con el periodo y el promedio`() = runTest {
        crear(); abrirSalon1()
        viewModel.aprobar(estudiantes[0], EstadoAprobacion.APROBADO)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify {
            api.aprobarEstudiante(match { it.estado == "APROBADO" && it.periodoId == 7 && it.salonId == 1 && it.promedioFinal == 15.0 })
        }
    }

    @Test fun `con periodo abierto no se puede aprobar`() = runTest {
        coEvery { periodoApi.listarPorAnio(any()) } returns ok(listOf(periodo(7, "Primaria", cerrado = false)))
        crear(); abrirSalon1()
        viewModel.aprobar(estudiantes[0], EstadoAprobacion.APROBADO)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 0) { api.aprobarEstudiante(any()) }
    }

    @Test fun `marcar pendientes incluye los que vienen sin estado`() = runTest {
        crear(); abrirSalon1()
        viewModel.seleccionarPendientes()
        assertEquals(setOf(10, 12), viewModel.uiState.value.seleccionados)
    }

    @Test fun `lote confirmado envia masivo y avisa si algunos fallaron`() = runTest {
        coEvery { api.aprobarMasivo(any()) } returns ok(BatchCommandResultDto(total = 2, succeeded = 1, failed = 1))
        crear(); abrirSalon1()
        viewModel.seleccionarPendientes()
        viewModel.pedirConfirmacionLote(EstadoAprobacion.APROBADO)
        assertEquals("APROBADO", viewModel.uiState.value.confirmarLote)
        viewModel.confirmarLote()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify {
            api.aprobarMasivo(match { r -> r.periodoId == 7 && r.aprobaciones.map { it.estudianteId }.toSet() == setOf(10, 12) && r.aprobaciones.all { it.estado == "APROBADO" } })
        }
        assertEquals("Se actualizaron 1 de 2; 1 fallaron", viewModel.uiState.value.errorGuardado)
        assertTrue(viewModel.uiState.value.seleccionados.isEmpty())
    }

    @Test fun `lote con promedio fuera de rango no se envia`() = runTest {
        coEvery { api.getEstudiantesSalon(1, any()) } returns ok(listOf(estudiantes[0].copy(promedioFinal = 25.0)))
        crear(); abrirSalon1()
        viewModel.seleccionarPendientes()
        viewModel.pedirConfirmacionLote(EstadoAprobacion.APROBADO)
        viewModel.confirmarLote()
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 0) { api.aprobarMasivo(any()) }
        assertTrue(viewModel.uiState.value.errorGuardado!!.contains("Ana"))
    }

    @Test fun `cambiar de anio recarga salones y periodos de ese anio`() = runTest {
        crear()
        val anio = viewModel.uiState.value.anio
        viewModel.cambiarAnio(anio - 1)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { api.getSalonesProfesor(anio - 1) }
        coVerify { periodoApi.listarPorAnio(anio - 1) }
    }

    @Test fun `sin APROBACION_MANAGE la pantalla queda en consulta`() = runTest {
        every { permisos.tieneCapability("APROBACION_MANAGE") } returns false
        crear()
        assertFalse(viewModel.puedeAprobar)
    }

    @Test fun `administrativo usa salones-admin`() = runTest {
        every { sesion.getRol() } returns "Director"
        coEvery { api.getSalonesAdmin(any()) } returns ok(salones)
        crear()
        coVerify { api.getSalonesAdmin(any()) }
        coVerify(exactly = 0) { api.getSalonesProfesor(any()) }
    }

    @Test fun `nivelPorOrden sigue el corte del web`() {
        assertEquals("Inicial", nivelPorOrden(3))
        assertEquals("Primaria", nivelPorOrden(4))
        assertEquals("Primaria", nivelPorOrden(9))
        assertEquals("Secundaria", nivelPorOrden(10))
    }
}
