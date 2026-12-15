package com.aulafelis.app.data.repository

import com.aulafelis.app.data.local.dao.RespuestaCacheDao
import com.aulafelis.app.data.local.entity.RespuestaCacheEntity
import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.ui.common.haceCuanto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

/** DAO en memoria: lo que interesa es el ida y vuelta por JSON, no Room. */
class DaoCacheEnMemoria : RespuestaCacheDao {
    val filas = mutableMapOf<String, RespuestaCacheEntity>()
    override suspend fun get(clave: String) = filas[clave]
    override suspend fun guardar(item: RespuestaCacheEntity) { filas[item.clave] = item }
    override suspend fun borrarTodo() = filas.clear()
}

class CacheRespuestasTest {

    private val dao = DaoCacheEnMemoria()
    private val cache = CacheRespuestas(dao) { 1_000L }
    private val ser = ListSerializer(String.serializer())
    private fun ok(vararg s: String) = RespuestaApi.exito(ApiResponse(success = true, data = s.toList()))

    @Test
    fun `con conexion devuelve lo del backend y lo guarda`() = runTest {
        val r = cache.leer("P:1:x", ser) { ok("a", "b") }
        assertEquals(listOf("a", "b"), r.datos)
        assertNull(r.guardadoEnMs)
        assertNotNull(dao.filas["P:1:x"])
    }

    @Test
    fun `sin conexion devuelve lo guardado con su fecha`() = runTest {
        cache.leer("P:1:x", ser) { ok("a") }
        val r = cache.leer("P:1:x", ser) { throw IOException("sin red") }
        assertEquals(listOf("a"), r.datos)
        assertEquals(1_000L, r.guardadoEnMs)
    }

    @Test
    fun `un 5xx usa lo guardado pero un 4xx no`() = runTest {
        cache.leer("P:1:x", ser) { ok("a") }
        assertEquals(listOf("a"), cache.leer("P:1:x", ser) { RespuestaApi.error(503) }.datos)
        val prohibido = cache.leer("P:1:x", ser) { RespuestaApi.error(403) }
        assertNull(prohibido.datos)
        assertNotNull(prohibido.error)
    }

    @Test
    fun `sin conexion y sin nada guardado devuelve error`() = runTest {
        val r = cache.leer("P:1:x", ser) { throw IOException("sin red") }
        assertNull(r.datos)
        assertEquals("sin red", r.error)
    }

    @Test
    fun `la clave separa usuarios`() = runTest {
        cache.leer(claveCache("Profesor", 1, "x"), ser) { ok("de 1") }
        val otro = cache.leer(claveCache("Profesor", 2, "x"), ser) { throw IOException() }
        assertNull(otro.datos)
    }

    @Test
    fun `haceCuanto redondea a la unidad que se lee`() {
        val min = 60_000L
        assertEquals("hace un momento", haceCuanto(0, 30_000))
        assertEquals("hace 5 min", haceCuanto(0, 5 * min))
        assertEquals("hace 3 h", haceCuanto(0, 190 * min))
        assertEquals("ayer", haceCuanto(0, 30 * 60 * min))
        assertEquals("hace 3 días", haceCuanto(0, 3 * 24 * 60 * min))
    }
}
