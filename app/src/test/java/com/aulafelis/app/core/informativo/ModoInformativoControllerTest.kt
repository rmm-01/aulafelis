package com.aulafelis.app.core.informativo

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.ExplicacionesApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ModoInformativoControllerTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: ExplicacionesApi
    private lateinit var controller: ModoInformativoController

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
        controller = ModoInformativoController(api)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `toggle prende y apaga el modo`() {
        assertFalse(controller.activo.value)
        controller.toggle()
        assertTrue(controller.activo.value)
        controller.toggle()
        assertFalse(controller.activo.value)
    }

    @Test
    fun `apagar el modo limpia el callout y el contenido`() = runTest {
        coEvery { api.resolver(listOf("a")) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = mapOf("a" to "Texto A"))
        )
        controller.registrarAncla("a")
        controller.refrescarContenido()
        controller.mostrarExplicacion("a")
        assertEquals("Texto A", controller.callout.value)

        controller.toggle() // prende (estaba apagado por defecto)
        controller.toggle() // apaga -> debe limpiar

        assertNull(controller.callout.value)
        assertTrue(controller.contenidoActual().isEmpty())
    }

    @Test
    fun `registrarAncla y desregistrarAncla llevan la cuenta de referencias`() {
        controller.registrarAncla("x")
        controller.registrarAncla("x")
        assertEquals(2, controller.anclasRegistradas.value["x"])

        controller.desregistrarAncla("x")
        assertEquals(1, controller.anclasRegistradas.value["x"])

        controller.desregistrarAncla("x")
        assertFalse(controller.anclasRegistradas.value.containsKey("x"))
    }

    @Test
    fun `desregistrar mas veces de las registradas no deja contador negativo`() {
        controller.registrarAncla("x")
        controller.desregistrarAncla("x")
        controller.desregistrarAncla("x")
        assertFalse(controller.anclasRegistradas.value.containsKey("x"))
    }

    @Test
    fun `mostrarExplicacion usa el mensaje generico si la ancla no tiene contenido`() {
        controller.mostrarExplicacion("sin-contenido")
        assertEquals(MENSAJE_EXPLICACION_GENERICA, controller.callout.value)
    }

    @Test
    fun `mostrarExplicacion usa el texto resuelto cuando existe`() = runTest {
        coEvery { api.resolver(listOf("a")) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = mapOf("a" to "Texto A"))
        )
        controller.registrarAncla("a")
        controller.refrescarContenido()

        controller.mostrarExplicacion("a")
        assertEquals("Texto A", controller.callout.value)
    }

    @Test
    fun `cerrarCallout limpia el callout`() {
        controller.mostrarExplicacion("cualquiera")
        assertNotNull(controller.callout.value)
        controller.cerrarCallout()
        assertNull(controller.callout.value)
    }

    @Test
    fun `refrescarContenido sin anclas registradas no llama al api`() = runTest {
        controller.refrescarContenido()
        coVerify(exactly = 0) { api.resolver(any()) }
        assertTrue(controller.contenidoActual().isEmpty())
    }

    @Test
    fun `refrescarContenido pide un batch con todas las anclas registradas`() = runTest {
        coEvery { api.resolver(any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = mapOf("a" to "A", "b" to "B"))
        )
        controller.registrarAncla("a")
        controller.registrarAncla("b")
        controller.refrescarContenido()

        assertEquals(mapOf("a" to "A", "b" to "B"), controller.contenidoActual())
    }

    @Test
    fun `refrescarContenido con error HTTP deja el contenido vacio sin crashear`() = runTest {
        coEvery { api.resolver(any()) } returns RespuestaApi.error(500)
        controller.registrarAncla("a")
        controller.refrescarContenido()

        assertTrue(controller.contenidoActual().isEmpty())
    }

    @Test
    fun `refrescarContenido con excepcion de red deja el contenido vacio sin crashear`() = runTest {
        coEvery { api.resolver(any()) } throws RuntimeException("timeout")
        controller.registrarAncla("a")
        controller.refrescarContenido()

        assertTrue(controller.contenidoActual().isEmpty())
    }
}
