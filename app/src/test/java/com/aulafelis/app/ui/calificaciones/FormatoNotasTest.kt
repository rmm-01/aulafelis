package com.aulafelis.app.ui.calificaciones

import com.aulafelis.app.data.network.dto.calificaciones.CalificacionConMiNotaDto
import com.aulafelis.app.data.network.dto.calificaciones.PromediosDto
import com.aulafelis.app.data.network.dto.configuracion.ConfiguracionCalificacionListDto
import com.aulafelis.app.data.network.dto.configuracion.ConfiguracionLiteralDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatoNotasTest {

    private val literal = ConfiguracionCalificacionListDto(
        id = 1, nivel = "Primaria", tipoCalificacion = "LITERAL", anio = 2026,
        literales = listOf(
            ConfiguracionLiteralDto(letra = "AD", descripcion = "Logro destacado", notaMinima = 18.0, notaMaxima = 20.0, orden = 1, esAprobatoria = true),
            ConfiguracionLiteralDto(letra = "A", descripcion = "Logro esperado", notaMinima = 14.0, notaMaxima = 17.0, orden = 2, esAprobatoria = true),
            ConfiguracionLiteralDto(letra = "B", descripcion = "En proceso", notaMinima = 11.0, notaMaxima = 13.0, orden = 3, esAprobatoria = true),
            ConfiguracionLiteralDto(letra = "C", descripcion = "En inicio", notaMinima = 0.0, notaMaxima = 10.0, orden = 4)
        )
    )

    @Test
    fun `escala literal redondea mitad hacia arriba antes de buscar la letra (INV-C13)`() {
        assertEquals("AD", formatearNota(17.5, literal))
        assertEquals("A", formatearNota(17.49, literal))
        assertEquals("C", formatearNota(10.4, literal))
    }

    @Test
    fun `escala vigesimal o ausente muestra la nota con un decimal`() {
        assertEquals("15.5", formatearNota(15.5, null))
        assertEquals("15.5", formatearNota(15.5, literal.copy(tipoCalificacion = "VIGESIMAL")))
    }

    @Test
    fun `promedio con cobertura cero no muestra cifra`() {
        val p = promedioCurso(PromediosDto(general = 0.0, promedioParcial = null, coberturaEvaluada = 0))
        assertNull(p.valor)
        assertEquals(SIN_CALIFICAR, p.rotulo)
    }

    @Test
    fun `promedio parcial lleva rotulo hasta el 100 por ciento`() {
        assertEquals(PromedioMostrado(14.2, "Parcial · 60 % evaluado"), promedioCurso(PromediosDto(general = 8.5, promedioParcial = 14.2, coberturaEvaluada = 60)))
        assertEquals(PromedioMostrado(15.0, null), promedioCurso(PromediosDto(general = 15.0, promedioParcial = 15.0, coberturaEvaluada = 100)))
    }

    @Test
    fun `backend sin cobertura cae al promedio general`() {
        assertEquals(PromedioMostrado(12.0, null), promedioCurso(PromediosDto(general = 12.0)))
    }

    @Test
    fun `evaluacion vencida sin nota cuenta como cero (INV-C12)`() {
        val base = CalificacionConMiNotaDto(id = 1, cursoContenidoId = 1, semanaId = 1, numeroSemana = 1, titulo = "T", peso = 0.2, fechaEvaluacion = "2026-10-01", tipo = "TAREA")
        assertNull(notaPresentada(base))
        assertEquals(0.0, notaPresentada(base.copy(vencida = true))!!, 0.0)
        assertEquals(16.0, notaPresentada(base.copy(nota = 16.0, vencida = true))!!, 0.0)
    }
}
