package com.aulafelis.app.data.repository

import com.aulafelis.app.data.local.dao.HorarioDao
import com.aulafelis.app.data.local.entity.HorarioEntity
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.horario.EstudianteHorarioItemDto
import com.aulafelis.app.data.network.dto.horario.HorarioItemDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi

class HorarioOfflineRepositoryTest {

    private lateinit var api: HorarioApi
    private lateinit var dao: HorarioDao
    private lateinit var repo: HorarioOfflineRepository

    private val horarioDto = HorarioItemDto(
        id = 1, cursoId = 10, cursoNombre = "Matemáticas",
        profesorNombre = "Prof. García", diaSemana = 1,
        horaInicio = "08:00", horaFin = "09:30"
    )

    private val horarioEntity = HorarioEntity(
        id = 1, cursoId = 10, cursoNombre = "Matemáticas",
        profesorNombre = "Prof. García", diaSemana = 1,
        horaInicio = "08:00", horaFin = "09:30",
        rol = "Profesor"
    )

    @Before
    fun setUp() {
        api = mockk()
        dao = mockk(relaxed = true)
        repo = HorarioOfflineRepository(api, dao)
    }

    @Test
    fun `getHorarios API exitosa guarda en cache`() = runTest {
        coEvery { api.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(horarioDto)))

        val result = repo.getHorarios("Profesor")

        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull()?.size)
        coVerify { dao.reemplazar("Profesor", any()) }
    }

    @Test
    fun `getHorarios API falla con cache retorna cache`() = runTest {
        coEvery { api.getHorarios() } throws Exception("timeout")
        coEvery { dao.getAll("Profesor") } returns listOf(horarioEntity)

        val result = repo.getHorarios("Profesor")

        assertTrue(result.isSuccess)
        assertEquals("Matemáticas", result.getOrNull()?.first()?.cursoNombre)
    }

    @Test
    fun `getHorarios API falla sin cache retorna failure`() = runTest {
        coEvery { api.getHorarios() } throws Exception("timeout")
        coEvery { dao.getAll("Profesor") } returns emptyList()

        val result = repo.getHorarios("Profesor")

        assertTrue(result.isFailure)
    }

    @Test
    fun `getMisHorarios API exitosa guarda en cache`() = runTest {
        val estudianteDto = EstudianteHorarioItemDto(
            id = 2, cursoNombre = "Historia",
            diaSemana = 3, horaInicio = "10:00", horaFin = "11:30"
        )
        coEvery { api.getMisHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(estudianteDto)))

        val result = repo.getMisHorarios("Estudiante")

        assertTrue(result.isSuccess)
        coVerify { dao.reemplazar("Estudiante", any()) }
    }

    @Test
    fun `getMisHorarios API falla con cache retorna cache`() = runTest {
        coEvery { api.getMisHorarios() } throws Exception("network")
        val cached = HorarioEntity(
            id = 2, cursoNombre = "Historia", diaSemana = 3,
            horaInicio = "10:00", horaFin = "11:30", rol = "Estudiante"
        )
        coEvery { dao.getAll("Estudiante") } returns listOf(cached)

        val result = repo.getMisHorarios("Estudiante")

        assertTrue(result.isSuccess)
        assertEquals("Historia", result.getOrNull()?.first()?.cursoNombre)
    }

    @Test
    fun `diaSemana 7 del backend se convierte a 0`() = runTest {
        val domingoDto = horarioDto.copy(diaSemana = 7)
        coEvery { api.getHorarios() } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(domingoDto)))

        val result = repo.getHorarios("Profesor")

        assertEquals(0, result.getOrNull()?.first()?.diaSemana)
    }

    @Test
    fun `limpiarCache borra toda la tabla`() = runTest {
        repo.limpiarCache()

        coVerify { dao.borrarTodo() }
    }
}
