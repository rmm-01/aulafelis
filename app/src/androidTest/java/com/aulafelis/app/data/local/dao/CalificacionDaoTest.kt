package com.aulafelis.app.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aulafelis.app.data.local.AulaFelisDatabase
import com.aulafelis.app.data.local.entity.CalificacionEstudianteEntity
import com.aulafelis.app.data.local.entity.CalificacionPromedioEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalificacionDaoTest {

    private lateinit var db: AulaFelisDatabase
    private lateinit var dao: CalificacionDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AulaFelisDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.calificacionDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun crearEval(id: Int, cursoId: Int = 10, nota: Double? = 18.0) =
        CalificacionEstudianteEntity(
            cursoContenidoId = cursoId, cursoNombre = "Matemáticas",
            salonDescripcion = "3ro A", evaluacionId = id,
            semanaId = 1, numeroSemana = 1, titulo = "Examen $id",
            peso = 0.5, fechaEvaluacion = "2026-06-01", tipo = "examen",
            nota = nota
        )

    @Test
    fun insertAndQuery() = runTest {
        dao.insertAll(listOf(crearEval(1), crearEval(2)))

        val result = dao.getAll()

        assertEquals(2, result.size)
    }

    @Test
    fun reemplazarBorraAnteriores() = runTest {
        dao.insertAll(listOf(crearEval(1), crearEval(2)))
        dao.reemplazar(listOf(crearEval(3)))

        val result = dao.getAll()

        assertEquals(1, result.size)
        assertEquals(3, result[0].evaluacionId)
    }

    @Test
    fun insertAndQueryPromedios() = runTest {
        val promedios = listOf(
            CalificacionPromedioEntity(cursoContenidoId = 10, tipoPeriodo = "semana", clave = "1", promedio = 18.0),
            CalificacionPromedioEntity(cursoContenidoId = 10, tipoPeriodo = "general", clave = "general", promedio = 17.5)
        )
        dao.insertPromedios(promedios)

        val result = dao.getPromedios(10)

        assertEquals(2, result.size)
    }

    @Test
    fun reemplazarPromediosBorraAnteriores() = runTest {
        dao.insertPromedios(listOf(
            CalificacionPromedioEntity(cursoContenidoId = 10, tipoPeriodo = "semana", clave = "1", promedio = 18.0)
        ))
        dao.reemplazarPromedios(listOf(
            CalificacionPromedioEntity(cursoContenidoId = 20, tipoPeriodo = "general", clave = "general", promedio = 15.0)
        ))

        val result = dao.getAllPromedios()

        assertEquals(1, result.size)
        assertEquals(20, result[0].cursoContenidoId)
    }

    @Test
    fun limpiarTodoBorraEvaluacionesYPromedios() = runTest {
        dao.insertAll(listOf(crearEval(1)))
        dao.insertPromedios(listOf(
            CalificacionPromedioEntity(cursoContenidoId = 10, tipoPeriodo = "general", clave = "general", promedio = 17.0)
        ))

        dao.limpiarTodo()

        assertEquals(0, dao.getAll().size)
        assertEquals(0, dao.getAllPromedios().size)
    }

    @Test
    fun evaluacionesOrdenadosPorCursoYSemana() = runTest {
        dao.insertAll(listOf(
            crearEval(1, cursoId = 20).copy(numeroSemana = 3),
            crearEval(2, cursoId = 10).copy(numeroSemana = 1),
            crearEval(3, cursoId = 10).copy(numeroSemana = 2)
        ))

        val result = dao.getAll()

        assertEquals(10, result[0].cursoContenidoId)
        assertEquals(1, result[0].numeroSemana)
        assertEquals(2, result[1].numeroSemana)
        assertEquals(20, result[2].cursoContenidoId)
    }
}
