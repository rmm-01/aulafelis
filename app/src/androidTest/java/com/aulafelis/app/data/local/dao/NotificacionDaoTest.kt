package com.aulafelis.app.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aulafelis.app.data.local.AulaFelisDatabase
import com.aulafelis.app.data.local.entity.NotificacionEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Cubre el [NotificacionDao] actual: la caché de avisos activos ya no guarda fecha ni estado de
 * lectura (eso vive en el backend), así que solo hay alta, orden, borrado y reemplazo.
 */
@RunWith(AndroidJUnit4::class)
class NotificacionDaoTest {

    private lateinit var db: AulaFelisDatabase
    private lateinit var dao: NotificacionDao

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AulaFelisDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.notificacionDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun crearNotif(id: Int, prioridad: String = "") =
        NotificacionEntity(id = id, titulo = "Aviso $id", mensaje = "Mensaje $id", prioridad = prioridad)

    @Test
    fun insertAndQuery() = runTest {
        dao.insertAll(listOf(crearNotif(1), crearNotif(2)))

        assertEquals(2, dao.getAll().size)
    }

    @Test
    fun ordenaPorPrioridadYLuegoIdDescendente() = runTest {
        dao.insertAll(listOf(crearNotif(1, "B"), crearNotif(2, "A"), crearNotif(3, "B")))

        assertEquals(listOf(3, 1, 2), dao.getAll().map { it.id })
    }

    @Test
    fun insertarMismoIdReemplaza() = runTest {
        dao.insertAll(listOf(crearNotif(1)))
        dao.insertAll(listOf(crearNotif(1).copy(titulo = "Nuevo")))

        val result = dao.getAll()
        assertEquals(1, result.size)
        assertEquals("Nuevo", result[0].titulo)
    }

    @Test
    fun reemplazarBorraAnteriores() = runTest {
        dao.insertAll(listOf(crearNotif(1), crearNotif(2)))
        dao.reemplazar(listOf(crearNotif(3)))

        assertEquals(listOf(3), dao.getAll().map { it.id })
    }

    @Test
    fun borrarTodoVacia() = runTest {
        dao.insertAll(listOf(crearNotif(1)))
        dao.borrarTodo()

        assertTrue(dao.getAll().isEmpty())
    }
}
