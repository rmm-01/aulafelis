package com.aulafelis.app.ui.auth

import com.aulafelis.app.data.network.api.PasswordRecoveryApi
import com.aulafelis.app.data.network.dto.auth.ResetearContrasenaResponse
import com.aulafelis.app.data.network.dto.auth.SolicitarOtpResponse
import com.aulafelis.app.data.network.dto.auth.VerificarOtpResponse
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import io.mockk.coVerify

@OptIn(ExperimentalCoroutinesApi::class)
class RecuperarContrasenaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: PasswordRecoveryApi
    private lateinit var viewModel: RecuperarContrasenaViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = RecuperarContrasenaViewModel(api)

    // El backend envuelve las respuestas de recuperación en ApiResponse<T> desde 2026-06-22
    private fun <T> ok(data: T) = RespuestaApi.exito(ApiResponse(success = true, data = data))

    @Test
    fun `estado inicial es paso SOLICITAR_OTP`() {
        viewModel = createViewModel()
        assertEquals(RecuperarPaso.SOLICITAR_OTP, viewModel.uiState.value.paso)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `solicitarOtp con DNI menor a 8 digitos muestra error`() {
        viewModel = createViewModel()
        viewModel.solicitarOtp("1234", "Profesor")
        assertEquals("El DNI debe tener 8 dígitos", viewModel.uiState.value.error)
        assertEquals(RecuperarPaso.SOLICITAR_OTP, viewModel.uiState.value.paso)
    }

    @Test
    fun `solicitarOtp exitoso avanza a paso VERIFICAR_OTP`() = runTest {
        coEvery { api.solicitarOtp(any()) } returns ok(
            SolicitarOtpResponse(success = true, mensaje = "Enviado", emailEnmascarado = "j***o@mail.com")
        )
        viewModel = createViewModel()
        viewModel.solicitarOtp("12345678", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(RecuperarPaso.VERIFICAR_OTP, viewModel.uiState.value.paso)
        assertEquals("j***o@mail.com", viewModel.uiState.value.emailEnmascarado)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `solicitarOtp con error HTTP muestra mensaje del backend`() = runTest {
        coEvery { api.solicitarOtp(any()) } returns RespuestaApi.error(400, """{"mensaje":"Usuario no encontrado"}""")
        viewModel = createViewModel()
        viewModel.solicitarOtp("12345678", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Usuario no encontrado", viewModel.uiState.value.error)
        assertEquals(RecuperarPaso.SOLICITAR_OTP, viewModel.uiState.value.paso)
    }

    @Test
    fun `verificarOtp con codigo menor a 6 digitos muestra error`() = runTest {
        coEvery { api.solicitarOtp(any()) } returns ok(
            SolicitarOtpResponse(success = true, emailEnmascarado = "j***o@mail.com")
        )
        viewModel = createViewModel()
        viewModel.solicitarOtp("12345678", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verificarOtp("123")
        assertEquals("El código debe tener 6 dígitos", viewModel.uiState.value.error)
    }

    @Test
    fun `verificarOtp exitoso avanza a paso NUEVA_CONTRASENA`() = runTest {
        coEvery { api.solicitarOtp(any()) } returns ok(
            SolicitarOtpResponse(success = true, emailEnmascarado = "j***o@mail.com")
        )
        coEvery { api.verificarOtp(any()) } returns ok(
            VerificarOtpResponse(success = true, resetToken = "jwt-token-123")
        )
        viewModel = createViewModel()
        viewModel.solicitarOtp("12345678", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verificarOtp("123456")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(RecuperarPaso.NUEVA_CONTRASENA, viewModel.uiState.value.paso)
    }

    @Test
    fun `verificarOtp con error HTTP muestra mensaje`() = runTest {
        coEvery { api.solicitarOtp(any()) } returns ok(
            SolicitarOtpResponse(success = true, emailEnmascarado = "j***o@mail.com")
        )
        coEvery { api.verificarOtp(any()) } returns RespuestaApi.error(400, """{"mensaje":"Código incorrecto. 4 intento(s) restante(s)."}""")
        viewModel = createViewModel()
        viewModel.solicitarOtp("12345678", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verificarOtp("000000")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.error!!.contains("incorrecto"))
    }

    @Test
    fun `resetearContrasena con contrasena corta muestra error`() = runTest {
        coEvery { api.solicitarOtp(any()) } returns ok(
            SolicitarOtpResponse(success = true, emailEnmascarado = "j***o@mail.com")
        )
        coEvery { api.verificarOtp(any()) } returns ok(
            VerificarOtpResponse(success = true, resetToken = "jwt-token-123")
        )
        viewModel = createViewModel()
        viewModel.solicitarOtp("12345678", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.verificarOtp("123456")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.resetearContrasena("abcde", "abcde")
        assertEquals("La contraseña debe tener al menos 6 caracteres", viewModel.uiState.value.error)
    }

    @Test
    fun `resetearContrasena con contrasenas distintas muestra error`() = runTest {
        coEvery { api.solicitarOtp(any()) } returns ok(
            SolicitarOtpResponse(success = true, emailEnmascarado = "j***o@mail.com")
        )
        coEvery { api.verificarOtp(any()) } returns ok(
            VerificarOtpResponse(success = true, resetToken = "jwt-token-123")
        )
        viewModel = createViewModel()
        viewModel.solicitarOtp("12345678", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.verificarOtp("123456")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.resetearContrasena("nueva1234", "otraCosa")
        assertEquals("Las contraseñas no coinciden", viewModel.uiState.value.error)
    }

    @Test
    fun `resetearContrasena exitoso avanza a paso COMPLETADO`() = runTest {
        coEvery { api.solicitarOtp(any()) } returns ok(
            SolicitarOtpResponse(success = true, emailEnmascarado = "j***o@mail.com")
        )
        coEvery { api.verificarOtp(any()) } returns ok(
            VerificarOtpResponse(success = true, resetToken = "jwt-token-123")
        )
        coEvery { api.resetearContrasena(any()) } returns ok(
            ResetearContrasenaResponse(success = true, mensaje = "Contraseña actualizada exitosamente")
        )
        viewModel = createViewModel()
        viewModel.solicitarOtp("12345678", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.verificarOtp("123456")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.resetearContrasena("nueva1234", "nueva1234")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(RecuperarPaso.COMPLETADO, viewModel.uiState.value.paso)
        assertEquals("Contraseña actualizada exitosamente", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `resetearContrasena con error HTTP muestra mensaje`() = runTest {
        coEvery { api.solicitarOtp(any()) } returns ok(
            SolicitarOtpResponse(success = true, emailEnmascarado = "j***o@mail.com")
        )
        coEvery { api.verificarOtp(any()) } returns ok(
            VerificarOtpResponse(success = true, resetToken = "jwt-token-123")
        )
        coEvery { api.resetearContrasena(any()) } returns RespuestaApi.error(400, """{"mensaje":"Token de restablecimiento inválido o expirado."}""")
        viewModel = createViewModel()
        viewModel.solicitarOtp("12345678", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.verificarOtp("123456")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.resetearContrasena("nueva1234", "nueva1234")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(RecuperarPaso.NUEVA_CONTRASENA, viewModel.uiState.value.paso)
        assertTrue(viewModel.uiState.value.error!!.contains("expirado"))
    }

    @Test
    fun `clearError limpia el error sin cambiar el paso`() {
        viewModel = createViewModel()
        viewModel.solicitarOtp("123", "Profesor")
        assertNotNull(viewModel.uiState.value.error)

        viewModel.clearError()
        assertNull(viewModel.uiState.value.error)
        assertEquals(RecuperarPaso.SOLICITAR_OTP, viewModel.uiState.value.paso)
    }

    @Test
    fun `verificarOtp con success false en 200 muestra el mensaje del backend`() = runTest {
        coEvery { api.solicitarOtp(any()) } returns ok(SolicitarOtpResponse(success = true))
        coEvery { api.verificarOtp(any()) } returns ok(VerificarOtpResponse(success = false, mensaje = "Código expirado"))
        viewModel = createViewModel()
        viewModel.solicitarOtp("12345678", "Profesor")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.verificarOtp("123456")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(RecuperarPaso.VERIFICAR_OTP, viewModel.uiState.value.paso)
        assertEquals("Código expirado", viewModel.uiState.value.error)
    }

    @Test
    fun `usarCodigoRespaldo valido salta directo a NUEVA_CONTRASENA sin pedir OTP`() = runTest {
        coEvery { api.usarBackupCode(any()) } returns ok(VerificarOtpResponse(success = true, resetToken = "jwt"))
        coEvery { api.resetearContrasena(any()) } returns ok(ResetearContrasenaResponse(success = true, mensaje = "Listo"))
        viewModel = createViewModel()
        viewModel.usarCodigoRespaldo("12345678", "Profesor", " ABCD1234 ")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(RecuperarPaso.NUEVA_CONTRASENA, viewModel.uiState.value.paso)
        coVerify(exactly = 0) { api.solicitarOtp(any()) }
        coVerify { api.usarBackupCode(match { it.code == "ABCD1234" && it.dni == "12345678" && it.rol == "Profesor" }) }

        viewModel.resetearContrasena("NUEVA1234", "NUEVA1234")
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { api.resetearContrasena(match { it.resetToken == "jwt" }) }
    }

    @Test
    fun `usarCodigoRespaldo rechazado muestra el mensaje y no avanza`() = runTest {
        coEvery { api.usarBackupCode(any()) } returns ok(VerificarOtpResponse(success = false, mensaje = "Código ya utilizado"))
        viewModel = createViewModel()
        viewModel.usarCodigoRespaldo("12345678", "Profesor", "ABCD1234")
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(RecuperarPaso.SOLICITAR_OTP, viewModel.uiState.value.paso)
        assertEquals("Código ya utilizado", viewModel.uiState.value.error)
    }

    @Test
    fun `usarCodigoRespaldo con DNI invalido no llama al backend`() {
        viewModel = createViewModel()
        viewModel.usarCodigoRespaldo("123", "Profesor", "ABCD1234")
        assertEquals("El DNI debe tener 8 dígitos", viewModel.uiState.value.error)
        coVerify(exactly = 0) { api.usarBackupCode(any()) }
    }
}
