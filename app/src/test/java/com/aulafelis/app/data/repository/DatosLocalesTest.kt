package com.aulafelis.app.data.repository

import com.aulafelis.app.data.local.entity.RespuestaCacheEntity
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class DatosLocalesTest {

    private val dao = DaoCacheEnMemoria()
    private val asistencia = mockk<AsistenciaOfflineRepository>(relaxed = true)
    private val datos = DatosLocales(asistencia, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true), dao)

    @Test
    fun `entrar con otro usuario borra lo del anterior`() = runTest {
        datos.prepararPara("Estudiante:11111111")
        dao.filas["Estudiante:1:contenido/5"] = RespuestaCacheEntity("Estudiante:1:contenido/5", "{}", 1)
        datos.prepararPara("Estudiante:22222222")
        coVerify(exactly = 2) { asistencia.limpiarCache() }
        assertTrue("Estudiante:1:contenido/5" !in dao.filas)
    }

    @Test
    fun `volver a entrar el mismo usuario conserva lo guardado`() = runTest {
        datos.prepararPara("Profesor:11111111")
        dao.filas["Profesor:1:contenido/5"] = RespuestaCacheEntity("Profesor:1:contenido/5", "{}", 1)
        datos.prepararPara("Profesor:11111111")
        coVerify(exactly = 1) { asistencia.limpiarCache() }
        assertTrue("Profesor:1:contenido/5" in dao.filas)
    }
}
