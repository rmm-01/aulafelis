package com.aulafelis.app.widget

import com.aulafelis.app.data.network.dto.horario.HorarioHoyItemDto
import com.aulafelis.app.domain.model.Rol
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.time.LocalTime

class MiDiaWidgetTest {

    private fun clase(inicio: String, fin: String, curso: String) =
        HorarioHoyItemDto(horarioId = 1, horaInicio = inicio, horaFin = fin, cursoNombre = curso)

    @Test
    fun `sin sesion vigente no llama al backend`() = runTest {
        val estado = cargarEstadoMiDia(false, Rol.PROFESOR, LocalTime.NOON) { fail("no debía pedir"); null }
        assertEquals(EstadoMiDia.SinSesion, estado)
    }

    @Test
    fun `roles sin horario propio no llaman al backend`() = runTest {
        val estado = cargarEstadoMiDia(true, Rol.DIRECTOR, LocalTime.NOON) { fail("no debía pedir"); null }
        assertEquals(EstadoMiDia.NoAplica, estado)
    }

    @Test
    fun `ordena por hora y destaca la clase en curso o la proxima`() = runTest {
        val estado = cargarEstadoMiDia(true, Rol.ESTUDIANTE, LocalTime.of(9, 30)) {
            listOf(clase("10:00:00", "11:00:00", "Historia"), clase("08:00", "09:00", "Mate"), clase("09:00", "10:00", "Arte"))
        } as EstadoMiDia.Clases
        assertEquals(listOf("Mate", "Arte", "Historia"), estado.clases.map { it.cursoNombre })
        assertEquals(1, estado.siguiente)
    }

    @Test
    fun `al terminar el dia ninguna clase queda destacada`() = runTest {
        val estado = cargarEstadoMiDia(true, Rol.PROFESOR, LocalTime.of(18, 0)) {
            listOf(clase("08:00", "09:00", "Mate"))
        } as EstadoMiDia.Clases
        assertEquals(null, estado.siguiente)
    }

    @Test
    fun `error o respuesta fallida muestran sin conexion`() = runTest {
        assertEquals(EstadoMiDia.SinConexion, cargarEstadoMiDia(true, Rol.PROFESOR, LocalTime.NOON) { null })
        assertEquals(EstadoMiDia.SinConexion, cargarEstadoMiDia(true, Rol.PROFESOR, LocalTime.NOON) { error("timeout") })
    }
}
