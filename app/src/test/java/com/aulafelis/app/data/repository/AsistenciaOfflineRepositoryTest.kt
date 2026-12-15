package com.aulafelis.app.data.repository

import com.aulafelis.app.data.local.dao.AsistenciaDao
import com.aulafelis.app.data.local.entity.AsistenciaDetalleEntity
import com.aulafelis.app.data.local.entity.AsistenciaResumenEntity
import com.aulafelis.app.data.local.entity.HijoApoderadoEntity
import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDetalleDto
import com.aulafelis.app.data.network.dto.asistencia.ConteoEstadosDto
import com.aulafelis.app.data.network.dto.asistencia.ConteoEstadosMensualDto
import com.aulafelis.app.data.network.dto.asistencia.HijoApoderadoDto
import com.aulafelis.app.data.network.dto.asistencia.ResumenAsistenciaDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi

class AsistenciaOfflineRepositoryTest {

    private lateinit var api: AsistenciaApi
    private lateinit var dao: AsistenciaDao
    private lateinit var repo: AsistenciaOfflineRepository

    private val detalleDto = AsistenciaDetalleDto(
        asistenciaId = 1,
        fecha = "2026-06-01",
        horaEntrada = "08:00",
        horaSalida = "13:00",
        estado = "PRESENTE",
        estadoCodigo = "A",
        estadoDescripcion = "Asistió"
    )

    private val resumenDto = ResumenAsistenciaDto(
        totalDias = 20,
        diasAsistidos = 18,
        faltas = 2,
        tardanzas = 0,
        porcentajeAsistencia = 90.0,
        detalle = listOf(detalleDto),
        conteoEstados = ConteoEstadosMensualDto(
            ingresos = ConteoEstadosDto(asistio = 18, tardanza = 0, falta = 2)
        ),
        graOrden = 10
    )

    @Before
    fun setUp() {
        api = mockk()
        dao = mockk(relaxed = true)
        repo = AsistenciaOfflineRepository(api, dao)
    }

    // --- getMisAsistenciasEstudiante ---

    @Test
    fun `API exitosa guarda en cache y retorna datos`() = runTest {
        coEvery { api.getMisAsistenciasEstudiante(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = resumenDto))

        val result = repo.getMisAsistenciasEstudiante(1, 6, 2026)

        assertTrue(result.isSuccess)
        assertEquals(20, result.getOrNull()?.totalDias)
        coVerify { dao.reemplazarDetalle(1, "estudiante", 6, 2026, any()) }
        coVerify { dao.insertResumen(any()) }
    }

    @Test
    fun `API falla con cache disponible retorna cache`() = runTest {
        coEvery { api.getMisAsistenciasEstudiante(any(), any()) } throws Exception("timeout")
        coEvery { dao.getDetalle(1, "estudiante", 6, 2026) } returns listOf(
            AsistenciaDetalleEntity(
                propietarioId = 1, tipoConsulta = "estudiante", mes = 6, anio = 2026,
                fecha = "2026-06-01", estado = "PRESENTE", estadoCodigo = "A",
                estadoDescripcion = "Asistió"
            )
        )
        coEvery { dao.getResumen(1, "estudiante", 6, 2026) } returns
            AsistenciaResumenEntity(
                propietarioId = 1, tipoConsulta = "estudiante", mes = 6, anio = 2026,
                totalDias = 20, conteoAsistio = 18
            )

        val result = repo.getMisAsistenciasEstudiante(1, 6, 2026)

        assertTrue(result.isSuccess)
        assertEquals(20, result.getOrNull()?.totalDias)
        assertEquals(1, result.getOrNull()?.detalle?.size)
    }

    @Test
    fun `API falla sin cache retorna failure`() = runTest {
        coEvery { api.getMisAsistenciasEstudiante(any(), any()) } throws Exception("timeout")
        coEvery { dao.getDetalle(1, "estudiante", 6, 2026) } returns emptyList()
        coEvery { dao.getResumen(1, "estudiante", 6, 2026) } returns null

        val result = repo.getMisAsistenciasEstudiante(1, 6, 2026)

        assertTrue(result.isFailure)
    }

    // --- getAsistenciaHijo ---

    @Test
    fun `getAsistenciaHijo API exitosa guarda y retorna`() = runTest {
        coEvery { api.getAsistenciaHijo(5, 6, 2026) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = resumenDto))

        val result = repo.getAsistenciaHijo(5, 6, 2026)

        assertTrue(result.isSuccess)
        coVerify { dao.reemplazarDetalle(5, "hijo", 6, 2026, any()) }
    }

    @Test
    fun `getAsistenciaHijo API falla usa cache`() = runTest {
        coEvery { api.getAsistenciaHijo(5, 6, 2026) } throws Exception("network")
        coEvery { dao.getDetalle(5, "hijo", 6, 2026) } returns listOf(
            AsistenciaDetalleEntity(
                propietarioId = 5, tipoConsulta = "hijo", mes = 6, anio = 2026,
                fecha = "2026-06-01", estado = "TARDE", estadoCodigo = "T",
                estadoDescripcion = "Tardanza"
            )
        )
        coEvery { dao.getResumen(5, "hijo", 6, 2026) } returns
            AsistenciaResumenEntity(
                propietarioId = 5, tipoConsulta = "hijo", mes = 6, anio = 2026,
                totalDias = 20
            )

        val result = repo.getAsistenciaHijo(5, 6, 2026)

        assertTrue(result.isSuccess)
    }

    // --- getHijosApoderado ---

    @Test
    fun `getHijosApoderado API exitosa guarda y retorna`() = runTest {
        val hijos = listOf(
            HijoApoderadoDto(estudianteId = 1, nombreCompleto = "Ana", grado = "1ro", seccion = "A")
        )
        coEvery { api.getHijosApoderado() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = hijos))

        val result = repo.getHijosApoderado()

        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull()?.size)
        coVerify { dao.reemplazarHijos(any()) }
    }

    @Test
    fun `getHijosApoderado API falla usa cache`() = runTest {
        coEvery { api.getHijosApoderado() } throws Exception("network")
        coEvery { dao.getHijos() } returns listOf(
            HijoApoderadoEntity(estudianteId = 1, nombreCompleto = "Ana", grado = "1ro", seccion = "A")
        )

        val result = repo.getHijosApoderado()

        assertTrue(result.isSuccess)
        assertEquals("Ana", result.getOrNull()?.first()?.nombreCompleto)
    }

    @Test
    fun `getHijosApoderado sin API y sin cache retorna failure`() = runTest {
        coEvery { api.getHijosApoderado() } throws Exception("network")
        coEvery { dao.getHijos() } returns emptyList()

        val result = repo.getHijosApoderado()

        assertTrue(result.isFailure)
    }

    // --- limpiarCache ---

    @Test
    fun `limpiarCache borra todas las tablas de asistencia`() = runTest {
        repo.limpiarCache()

        coVerify { dao.borrarTodoDetalle() }
        coVerify { dao.borrarTodoResumen() }
        coVerify { dao.borrarTodoHijos() }
    }
}
