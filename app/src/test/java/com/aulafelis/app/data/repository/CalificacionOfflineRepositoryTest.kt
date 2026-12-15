package com.aulafelis.app.data.repository

import com.aulafelis.app.data.local.dao.CalificacionDao
import com.aulafelis.app.data.local.entity.CalificacionEstudianteEntity
import com.aulafelis.app.data.local.entity.CalificacionPromedioEntity
import com.aulafelis.app.data.network.api.CalificacionesApi
import com.aulafelis.app.data.network.dto.calificaciones.CalificacionConMiNotaDto
import com.aulafelis.app.data.network.dto.calificaciones.EstudianteMisNotasDto
import com.aulafelis.app.data.network.dto.calificaciones.PromedioSemanaDto
import com.aulafelis.app.data.network.dto.calificaciones.PromedioPeriodoDto
import com.aulafelis.app.data.network.dto.calificaciones.PromediosDto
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

class CalificacionOfflineRepositoryTest {

    private lateinit var api: CalificacionesApi
    private lateinit var dao: CalificacionDao
    private lateinit var repo: CalificacionOfflineRepository

    private val evalDto = CalificacionConMiNotaDto(
        id = 1, cursoContenidoId = 10, semanaId = 1, numeroSemana = 1,
        titulo = "Examen parcial", peso = 0.4, fechaEvaluacion = "2026-06-01",
        tipo = "examen", nota = 18.5, observacion = null
    )

    private val misNotasDto = EstudianteMisNotasDto(
        cursoContenidoId = 10,
        cursoNombre = "Matemáticas",
        salonDescripcion = "3ro A",
        evaluaciones = listOf(evalDto),
        promedios = PromediosDto(
            porSemana = listOf(PromedioSemanaDto(1, 18.5)),
            porPeriodo = listOf(PromedioPeriodoDto("Bimestre I", 17.0)),
            general = 17.5
        )
    )

    @Before
    fun setUp() {
        api = mockk()
        dao = mockk(relaxed = true)
        repo = CalificacionOfflineRepository(api, dao)
    }

    @Test
    fun `getMisNotas API exitosa guarda evaluaciones y promedios en cache`() = runTest {
        coEvery { api.getMisNotas() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(misNotasDto)))

        val result = repo.getMisNotas()

        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull()?.size)
        assertEquals("Matemáticas", result.getOrNull()?.first()?.cursoNombre)
        coVerify { dao.reemplazar(any()) }
        coVerify { dao.reemplazarPromedios(any()) }
    }

    @Test
    fun `getMisNotas API falla con cache reconstruye DTOs`() = runTest {
        coEvery { api.getMisNotas() } throws Exception("timeout")
        coEvery { dao.getAll() } returns listOf(
            CalificacionEstudianteEntity(
                localId = 1, cursoContenidoId = 10, cursoNombre = "Matemáticas",
                salonDescripcion = "3ro A", evaluacionId = 1, semanaId = 1,
                numeroSemana = 1, titulo = "Examen parcial", peso = 0.4,
                fechaEvaluacion = "2026-06-01", tipo = "examen", nota = 18.5
            )
        )
        coEvery { dao.getAllPromedios() } returns listOf(
            CalificacionPromedioEntity(cursoContenidoId = 10, tipoPeriodo = "semana", clave = "1", promedio = 18.5),
            CalificacionPromedioEntity(cursoContenidoId = 10, tipoPeriodo = "periodo", clave = "Bimestre I", promedio = 17.0),
            CalificacionPromedioEntity(cursoContenidoId = 10, tipoPeriodo = "general", clave = "general", promedio = 17.5)
        )

        val result = repo.getMisNotas()

        assertTrue(result.isSuccess)
        val curso = result.getOrNull()?.first()!!
        assertEquals("Matemáticas", curso.cursoNombre)
        assertEquals(18.5, curso.evaluaciones.first().nota)
        assertEquals(17.5, curso.promedios.general)
        assertEquals(1, curso.promedios.porSemana.size)
        assertEquals(1, curso.promedios.porPeriodo.size)
    }

    @Test
    fun `getMisNotas API falla sin cache retorna failure`() = runTest {
        coEvery { api.getMisNotas() } throws Exception("timeout")
        coEvery { dao.getAll() } returns emptyList()

        val result = repo.getMisNotas()

        assertTrue(result.isFailure)
    }

    @Test
    fun `getMisNotas agrupa evaluaciones por curso correctamente`() = runTest {
        val eval2 = evalDto.copy(id = 2, cursoContenidoId = 20, titulo = "Práctica")
        val curso2 = misNotasDto.copy(
            cursoContenidoId = 20, cursoNombre = "Lenguaje",
            evaluaciones = listOf(eval2),
            promedios = PromediosDto(general = 15.0)
        )
        coEvery { api.getMisNotas() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(misNotasDto, curso2)))

        val result = repo.getMisNotas()

        assertEquals(2, result.getOrNull()?.size)
    }

    @Test
    fun `limpiarCache borra evaluaciones y promedios`() = runTest {
        repo.limpiarCache()

        coVerify { dao.limpiarTodo() }
    }
}
