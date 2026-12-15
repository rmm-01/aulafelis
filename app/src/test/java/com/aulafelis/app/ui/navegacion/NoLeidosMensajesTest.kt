package com.aulafelis.app.ui.navegacion

import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.api.MensajeriaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.mensajeria.ConversacionListDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class NoLeidosMensajesTest {

    private fun conv(asunto: String, noLeidos: Int) = ConversacionListDto(
        id = 1, asunto = asunto, creadorDni = "", creadorNombre = "", fechaCreacion = "", mensajesNoLeidos = noLeidos
    )

    private var reloj = 0L
    private val api = mockk<MensajeriaApi>()
    private val contador = NoLeidosMensajes(api) { reloj }

    private fun responde(vararg c: ConversacionListDto) {
        coEvery { api.listarConversaciones(null) } returns RespuestaApi.exito(ApiResponse(success = true, data = c.toList()))
    }

    @Test
    fun `cuenta los no leidos sin los hilos del foro`() = runTest {
        responde(conv("Tarea", 2), conv("Foro: Dudas", 5), conv("Reunión", 1))
        contador.refrescar()
        assertEquals(3, contador.total.value)
    }

    @Test
    fun `dentro del intervalo no vuelve a consultar salvo que se fuerce`() = runTest {
        responde(conv("Tarea", 2))
        contador.refrescar()
        reloj += NoLeidosMensajes.INTERVALO_MS - 1
        contador.refrescar()
        coVerify(exactly = 1) { api.listarConversaciones(null) }

        contador.refrescar(forzar = true)
        coVerify(exactly = 2) { api.listarConversaciones(null) }
    }

    @Test
    fun `limpiar pone cero y permite consultar enseguida`() = runTest {
        responde(conv("Tarea", 4))
        contador.refrescar()
        contador.limpiar()
        assertEquals(0, contador.total.value)
        contador.refrescar()
        coVerify(exactly = 2) { api.listarConversaciones(null) }
    }

    @Test
    fun `un error conserva el ultimo numero`() = runTest {
        responde(conv("Tarea", 4))
        contador.refrescar()
        coEvery { api.listarConversaciones(null) } returns RespuestaApi.error(500)
        contador.refrescar(forzar = true)
        assertEquals(4, contador.total.value)
    }
}
