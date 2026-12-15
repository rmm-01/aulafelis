package com.aulafelis.app.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aulafelis.app.data.local.AulaFelisDatabase
import com.aulafelis.app.data.local.entity.AsistenciaDetalleEntity
import com.aulafelis.app.data.local.entity.AsistenciaResumenEntity
import com.aulafelis.app.data.local.entity.HijoApoderadoEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AsistenciaDaoTest {

    private lateinit var db: AulaFelisDatabase
    private lateinit var dao: AsistenciaDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AulaFelisDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.asistenciaDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun crearDetalle(fecha: String, estado: String = "PRESENTE") =
        AsistenciaDetalleEntity(
            propietarioId = 1, tipoConsulta = "estudiante", mes = 6, anio = 2026,
            fecha = fecha, estado = estado, estadoCodigo = "A", estadoDescripcion = "Asistió"
        )

    @Test
    fun insertAndQueryDetalle() = runTest {
        val items = listOf(crearDetalle("2026-06-01"), crearDetalle("2026-06-02"))
        dao.insertDetalle(items)

        val result = dao.getDetalle(1, "estudiante", 6, 2026)

        assertEquals(2, result.size)
        assertEquals("2026-06-01", result[0].fecha)
    }

    @Test
    fun reemplazarDetalleBorraAnteriores() = runTest {
        dao.insertDetalle(listOf(crearDetalle("2026-06-01"), crearDetalle("2026-06-02")))
        dao.reemplazarDetalle(1, "estudiante", 6, 2026, listOf(crearDetalle("2026-06-03")))

        val result = dao.getDetalle(1, "estudiante", 6, 2026)

        assertEquals(1, result.size)
        assertEquals("2026-06-03", result[0].fecha)
    }

    @Test
    fun detalleNoMezclaTiposDistintos() = runTest {
        dao.insertDetalle(listOf(crearDetalle("2026-06-01")))
        val hijoDetalle = crearDetalle("2026-06-01").copy(
            propietarioId = 5, tipoConsulta = "hijo"
        )
        dao.insertDetalle(listOf(hijoDetalle))

        val estudiante = dao.getDetalle(1, "estudiante", 6, 2026)
        val hijo = dao.getDetalle(5, "hijo", 6, 2026)

        assertEquals(1, estudiante.size)
        assertEquals(1, hijo.size)
    }

    @Test
    fun observarDetalleEmiteFlow() = runTest {
        dao.insertDetalle(listOf(crearDetalle("2026-06-01")))

        val result = dao.observarDetalle(1, "estudiante", 6, 2026).first()

        assertEquals(1, result.size)
    }

    @Test
    fun insertAndQueryResumen() = runTest {
        val resumen = AsistenciaResumenEntity(
            propietarioId = 1, tipoConsulta = "estudiante", mes = 6, anio = 2026,
            totalDias = 20, conteoAsistio = 18, conteoFalta = 2
        )
        dao.insertResumen(resumen)

        val result = dao.getResumen(1, "estudiante", 6, 2026)

        assertNotNull(result)
        assertEquals(20, result?.totalDias)
        assertEquals(18, result?.conteoAsistio)
    }

    @Test
    fun getResumenRetornaNullSiNoExiste() = runTest {
        val result = dao.getResumen(99, "estudiante", 1, 2026)

        assertNull(result)
    }

    @Test
    fun insertAndQueryHijos() = runTest {
        val hijos = listOf(
            HijoApoderadoEntity(estudianteId = 1, nombreCompleto = "Ana", grado = "1ro", seccion = "A"),
            HijoApoderadoEntity(estudianteId = 2, nombreCompleto = "Luis", grado = "3ro", seccion = "B")
        )
        dao.insertHijos(hijos)

        val result = dao.getHijos()

        assertEquals(2, result.size)
    }

    @Test
    fun reemplazarHijosBorraAnteriores() = runTest {
        dao.insertHijos(listOf(
            HijoApoderadoEntity(estudianteId = 1, nombreCompleto = "Ana", grado = "1ro", seccion = "A")
        ))
        dao.reemplazarHijos(listOf(
            HijoApoderadoEntity(estudianteId = 3, nombreCompleto = "Pedro", grado = "2do", seccion = "C")
        ))

        val result = dao.getHijos()

        assertEquals(1, result.size)
        assertEquals("Pedro", result[0].nombreCompleto)
    }

    @Test
    fun borrarTodoLimpiaTodasLasTablas() = runTest {
        dao.insertDetalle(listOf(crearDetalle("2026-06-01")))
        dao.insertResumen(AsistenciaResumenEntity(
            propietarioId = 1, tipoConsulta = "estudiante", mes = 6, anio = 2026, totalDias = 20
        ))
        dao.insertHijos(listOf(
            HijoApoderadoEntity(estudianteId = 1, nombreCompleto = "Ana", grado = "1ro", seccion = "A")
        ))

        dao.borrarTodoDetalle()
        dao.borrarTodoResumen()
        dao.borrarTodoHijos()

        assertEquals(0, dao.getDetalle(1, "estudiante", 6, 2026).size)
        assertNull(dao.getResumen(1, "estudiante", 6, 2026))
        assertEquals(0, dao.getHijos().size)
    }
}
