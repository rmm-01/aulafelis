package com.aulafelis.app.core

import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Cubre la comparación que decide si se muestra el diálogo de "actualización disponible".
 * Antes vivía como función privada en `MainActivity` y no tenía ningún test; al bajar a
 * `commonMain` en la fase 5.5 se volvió testeable.
 */
class VersionesTest {

    @Test
    fun `version anterior a la minima da negativo`() {
        assertTrue(compararVersiones("2.21.0", "2.22.0") < 0)
    }

    @Test
    fun `version posterior a la minima da positivo`() {
        assertTrue(compararVersiones("2.23.0", "2.22.0") > 0)
    }

    @Test
    fun `version igual a la minima da cero`() {
        assertEquals(0, compararVersiones("2.22.0", "2.22.0"))
    }

    @Test
    fun `distinta cantidad de componentes se rellena con ceros`() {
        assertEquals(0, compararVersiones("2.22", "2.22.0"))
        assertTrue(compararVersiones("2.22", "2.22.1") < 0)
    }

    @Test
    fun `compara por numero y no alfabeticamente`() {
        // "10" < "9" como texto; como numero es al reves.
        assertTrue(compararVersiones("2.10.0", "2.9.0") > 0)
    }

    @Test
    fun `tolera el versionCode entre parentesis que trae InfoApp`() {
        // InfoApp.version es "2.22.0 (35)": el ultimo componente llega como "0 (35)".
        assertEquals(0, compararVersiones("2.22.0 (35)", "2.22.0"))
        assertTrue(compararVersiones("2.22.0 (35)", "2.23.0") < 0)
    }

    @Test
    fun `una version vacia se trata como cero y nunca fuerza actualizacion hacia atras`() {
        assertTrue(compararVersiones("", "1.0.0") < 0)
        assertEquals(0, compararVersiones("", ""))
    }
}
