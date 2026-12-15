package com.aulafelis.app.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aulafelis.app.data.local.AulaFelisDatabase
import com.aulafelis.app.data.local.entity.HorarioEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HorarioDaoTest {

    private lateinit var db: AulaFelisDatabase
    private lateinit var dao: HorarioDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AulaFelisDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.horarioDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun crearHorario(id: Int, dia: Int, rol: String = "Profesor") =
        HorarioEntity(
            id = id, cursoNombre = "Matemáticas", diaSemana = dia,
            horaInicio = "08:00", horaFin = "09:30", rol = rol
        )

    @Test
    fun insertAndQuery() = runTest {
        dao.insertAll(listOf(crearHorario(1, 1), crearHorario(2, 3)))

        val result = dao.getAll("Profesor")

        assertEquals(2, result.size)
    }

    @Test
    fun reemplazarBorraAnterioresDelMismoRol() = runTest {
        dao.insertAll(listOf(crearHorario(1, 1), crearHorario(2, 2)))
        dao.reemplazar("Profesor", listOf(crearHorario(3, 4)))

        val result = dao.getAll("Profesor")

        assertEquals(1, result.size)
        assertEquals(3, result[0].id)
    }

    @Test
    fun rolesDistintosNoSeInterfieren() = runTest {
        dao.insertAll(listOf(crearHorario(1, 1, "Profesor")))
        dao.insertAll(listOf(crearHorario(2, 2, "Estudiante")))

        assertEquals(1, dao.getAll("Profesor").size)
        assertEquals(1, dao.getAll("Estudiante").size)

        dao.borrarPorRol("Profesor")

        assertEquals(0, dao.getAll("Profesor").size)
        assertEquals(1, dao.getAll("Estudiante").size)
    }

    @Test
    fun observarEmiteFlow() = runTest {
        dao.insertAll(listOf(crearHorario(1, 1)))

        val result = dao.observar("Profesor").first()

        assertEquals(1, result.size)
    }

    @Test
    fun resultadosOrdenadosPorDiaYHora() = runTest {
        dao.insertAll(listOf(
            crearHorario(1, 3).copy(horaInicio = "10:00"),
            crearHorario(2, 1).copy(horaInicio = "08:00"),
            crearHorario(3, 1).copy(horaInicio = "14:00")
        ))

        val result = dao.getAll("Profesor")

        assertEquals(1, result[0].diaSemana)
        assertEquals("08:00", result[0].horaInicio)
        assertEquals("14:00", result[1].horaInicio)
        assertEquals(3, result[2].diaSemana)
    }
}
