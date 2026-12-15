package com.aulafelis.app.ui.asistencia

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDetalleDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaDto
import com.aulafelis.app.data.network.dto.asistencia.EstudianteAsistenciaDto
import com.aulafelis.app.data.network.dto.asistencia.SalonDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfesorAsistenciaSalonesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: AsistenciaApi

    private fun salon(id: Int, grado: String, seccion: String, orden: Int) =
        SalonDto(salonId = id, grado = grado, gradoCodigo = "", graOrden = orden, seccion = seccion, nombreSalon = "$grado $seccion", anio = 2026, totalEstudiantes = 20)

    private fun <T> ok(data: T) = RespuestaApi.exito(ApiResponse(success = true, data = data))

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `un solo salon se abre solo y carga el dia con el endpoint del profesor`() = runTest {
        val s = salon(1, "3ro Primaria", "A", 6)
        coEvery { api.getSalonesProfesor() } returns ok(listOf(s))
        coEvery { api.getAsistenciaDiaProfesor(any(), any(), any()) } returns ok(AsistenciaDiaDto(estudiantes = emptyList()))

        val vm = ProfesorAsistenciaSalonesViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(s, vm.uiState.value.salonSeleccionado)
        coVerify { api.getAsistenciaDiaProfesor("3ro Primaria", "A", vm.uiState.value.fecha.toString()) }
        coVerify(exactly = 0) { api.getAsistenciaDiaSalon(any(), any(), any()) }
    }

    @Test
    fun `salon sin biometrico (INV-C11) no consulta asistencia`() = runTest {
        coEvery { api.getSalonesProfesor() } returns ok(listOf(salon(1, "1ro Primaria", "A", 4)))

        val vm = ProfesorAsistenciaSalonesViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, vm.uiState.value.salonSeleccionado?.salonId)
        coVerify(exactly = 0) { api.getAsistenciaDiaProfesor(any(), any(), any()) }
    }

    @Test
    fun `vista mes pide profesor grado con mes y anio de la fecha`() = runTest {
        coEvery { api.getSalonesProfesor() } returns ok(listOf(salon(1, "5to Primaria", "B", 8), salon(2, "6to Primaria", "A", 9)))
        val vm = ProfesorAsistenciaSalonesViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNull(vm.uiState.value.salonSeleccionado)

        vm.seleccionarSalon(vm.uiState.value.salones.first())
        vm.cambiarFecha(LocalDate(2026, 10, 15))
        vm.cambiarVista(VistaAsistencia.MES)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { api.getAsistenciaGradoProfesor("5to Primaria", "B", 10, 2026) }
    }

    @Test
    fun `moverMes cruza el cambio de anio y fija el dia 1`() = runTest {
        coEvery { api.getSalonesProfesor() } returns ok(emptyList())
        val vm = ProfesorAsistenciaSalonesViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.cambiarFecha(LocalDate(2026, 1, 31))
        vm.moverMes(-1)
        assertEquals(LocalDate(2025, 12, 1), vm.uiState.value.fecha)
        vm.moverMes(2)
        assertEquals(LocalDate(2026, 2, 1), vm.uiState.value.fecha)
    }

    @Test
    fun `justificar envia la fecha seleccionada y recarga el dia`() = runTest {
        coEvery { api.getSalonesProfesor() } returns ok(listOf(salon(1, "4to Primaria", "A", 7)))
        coEvery { api.justificarAsistencia(any()) } returns ok("ok")
        val vm = ProfesorAsistenciaSalonesViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()
        vm.cambiarFecha(LocalDate(2026, 11, 3))
        testDispatcher.scheduler.advanceUntilIdle()

        vm.justificar(55, "Cita médica")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { api.justificarAsistencia(match { it.estudianteId == 55 && it.fecha == "2026-11-03" && !it.quitar }) }
        coVerify(atLeast = 3) { api.getAsistenciaDiaProfesor(any(), any(), any()) }
        assertEquals("Asistencia justificada", vm.uiState.value.mensajeExito)
    }

    @Test
    fun `aMatrizMensual arma una celda por dia y cuenta A F T J`() {
        fun det(fecha: String, codigo: String) = AsistenciaDetalleDto(fecha = fecha, estadoCodigo = codigo)
        val matriz = aMatrizMensual(
            listOf(
                EstudianteAsistenciaDto(
                    estudianteId = 1, dni = "00000001", nombreCompleto = "Zoe", grado = "", seccion = "",
                    asistencias = listOf(det("2026-10-02T00:00:00", "T"), det("2026-10-01T00:00:00", "A"), det("2026-10-05", "J"), det("basura", "F"))
                ),
                EstudianteAsistenciaDto(estudianteId = 2, dni = null, nombreCompleto = "Ana", grado = "", seccion = "", asistencias = emptyList())
            )
        )

        assertEquals(listOf("Ana", "Zoe"), matriz.map { it.nombreCompleto })
        val zoe = matriz[1]
        assertEquals(listOf(1, 2, 5), zoe.asistenciasDiarias!!.map { it.dia })
        assertEquals(listOf(1, 1, 0, 1), listOf(zoe.totalAsistencias, zoe.totalTardanzas, zoe.totalFaltas, zoe.totalJustificados))
        assertTrue(matriz[0].asistenciasDiarias!!.isEmpty())
    }
}
