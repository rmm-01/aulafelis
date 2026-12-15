package com.aulafelis.app.ui.configuracion

import com.aulafelis.app.data.network.api.ConfiguracionCalificacionApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.configuracion.ConfiguracionCalificacionListDto
import com.aulafelis.app.data.network.dto.configuracion.ConfiguracionLiteralDto
import com.aulafelis.app.data.network.dto.configuracion.CrearConfiguracionLiteralRequest
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import com.aulafelis.app.core.util.DateFormatters

@OptIn(ExperimentalCoroutinesApi::class)
class ConfiguracionCalificacionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: ConfiguracionCalificacionApi
    private lateinit var viewModel: ConfiguracionCalificacionViewModel

    private val anio = DateFormatters.hoyLocal().year

    private val configPrimaria = ConfiguracionCalificacionListDto(
        id = 1, nivel = "Primaria", tipoCalificacion = "LITERAL",
        notaMinAprobatoria = null, anio = anio,
        literales = listOf(
            ConfiguracionLiteralDto(id = 1, letra = "AD", descripcion = "Logro Destacado", notaMinima = 18.0, notaMaxima = 20.0, orden = 1, esAprobatoria = true),
            ConfiguracionLiteralDto(id = 2, letra = "A", descripcion = "Logrado", notaMinima = 14.0, notaMaxima = 17.0, orden = 2, esAprobatoria = true)
        )
    )

    private val configSecundaria = ConfiguracionCalificacionListDto(
        id = 2, nivel = "Secundaria", tipoCalificacion = "NUMERICO",
        notaMinAprobatoria = 11.0, anio = anio
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk()
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `carga configuraciones por anio exitosamente`() = runTest {
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.exito(ApiResponse(data = listOf(configPrimaria, configSecundaria)))
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(2, state.configuraciones.size)
    }

    @Test
    fun `error HTTP setea error en state`() = runTest {
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.error(500)
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNotNull(viewModel.uiState.value.error)
    }

    @Test
    fun `configActual retorna config del nivel seleccionado`() = runTest {
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.exito(ApiResponse(data = listOf(configPrimaria, configSecundaria)))
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Primaria", viewModel.uiState.value.configActual?.nivel)

        viewModel.cambiarNivel("Secundaria")
        assertEquals("Secundaria", viewModel.uiState.value.configActual?.nivel)
        assertEquals("NUMERICO", viewModel.uiState.value.configActual?.tipoCalificacion)
    }

    @Test
    fun `configActual retorna null si nivel no tiene config`() = runTest {
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.exito(ApiResponse(data = listOf(configPrimaria)))
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarNivel("Inicial")
        assertNull(viewModel.uiState.value.configActual)
    }

    @Test
    fun `configActual matchea nivel en mayusculas del backend (normalizacion CC_Nivel)`() = runTest {
        val configPrimariaBackend = configPrimaria.copy(nivel = "PRIMARIA")
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.exito(ApiResponse(data = listOf(configPrimariaBackend)))
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Primaria", viewModel.uiState.value.nivelSeleccionado)
        assertEquals("PRIMARIA", viewModel.uiState.value.configActual?.nivel)
    }

    @Test
    fun `cambiarAnio recarga datos`() = runTest {
        coEvery { api.listarPorAnio(any()) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cambiarAnio(2025)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2025, viewModel.uiState.value.anioSeleccionado)
        coVerify(exactly = 1) { api.listarPorAnio(2025) }
    }

    @Test
    fun `crear configuracion exitosamente cierra dialog y recarga`() = runTest {
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogCrear()
        assertTrue(viewModel.uiState.value.dialogAbierto)

        viewModel.crear("Primaria", "LITERAL", null, listOf(
            CrearConfiguracionLiteralRequest("AD", "Logro Destacado", 18.0, 20.0, 1, true)
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun `crear con error setea errorGuardado`() = runTest {
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crear(any()) } returns RespuestaApi.error(400)
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear("Primaria", "NUMERICO", 11.0, emptyList())
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun `actualizar configuracion exitosamente cierra dialog`() = runTest {
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.exito(ApiResponse(data = listOf(configSecundaria)))
        coEvery { api.actualizar(eq(2), any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(configSecundaria)
        assertTrue(viewModel.uiState.value.dialogAbierto)
        assertNotNull(viewModel.uiState.value.editando)

        viewModel.actualizar(2, "NUMERICO", 12.0, emptyList())
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editando)
    }

    @Test
    fun `actualizar con error setea errorGuardado`() = runTest {
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.exito(ApiResponse(data = listOf(configSecundaria)))
        coEvery { api.actualizar(eq(2), any()) } returns RespuestaApi.error(400)
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.actualizar(2, "NUMERICO", 12.0, emptyList())
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `cerrarDialog limpia estado`() = runTest {
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogEditar(configPrimaria)
        viewModel.cerrarDialog()

        assertFalse(viewModel.uiState.value.dialogAbierto)
        assertNull(viewModel.uiState.value.editando)
    }

    @Test
    fun `crear exitoso setea mensajeExito`() = runTest {
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear("Primaria", "LITERAL", null, listOf(
            CrearConfiguracionLiteralRequest("AD", "Logro Destacado", 18.0, 20.0, 1, true)
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Configuración creada", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse<JsonElement>(data = JsonNull))
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear("Primaria", "LITERAL", null, emptyList())
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `nivel por defecto es Primaria`() = runTest {
        coEvery { api.listarPorAnio(anio) } returns RespuestaApi.exito(ApiResponse(data = emptyList()))
        viewModel = ConfiguracionCalificacionViewModel(api)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Primaria", viewModel.uiState.value.nivelSeleccionado)
    }

    // ── errorRangoLiterales (función pura, sin red) ──────────────────────────

    private fun literal(letra: String, min: Double?, max: Double?) = CrearConfiguracionLiteralRequest(
        letra = letra, descripcion = "", notaMinima = min, notaMaxima = max, orden = 0, esAprobatoria = false
    )

    @Test
    fun `tipo NUMERICO nunca valida rangos`() {
        val literales = listOf(literal("A", 15.0, 10.0)) // invertido a propósito
        assertNull(ConfiguracionCalificacionViewModel.errorRangoLiterales("NUMERICO", literales))
    }

    @Test
    fun `escala sin solapes ni inversiones no da error`() {
        val literales = listOf(
            literal("AD", 18.0, 20.0),
            literal("A", 14.0, 17.0),
            literal("B", 11.0, 13.0),
            literal("C", 0.0, 10.0),
        )
        assertNull(ConfiguracionCalificacionViewModel.errorRangoLiterales("LITERAL", literales))
    }

    @Test
    fun `literales con algun extremo nulo se ignoran en la validacion`() {
        val literales = listOf(literal("AD", 18.0, null), literal("A", null, 17.0))
        assertNull(ConfiguracionCalificacionViewModel.errorRangoLiterales("LITERAL", literales))
    }

    @Test
    fun `rango invertido reporta la letra`() {
        val literales = listOf(literal("AD", 20.0, 18.0))
        val error = ConfiguracionCalificacionViewModel.errorRangoLiterales("LITERAL", literales)
        assertNotNull(error)
        assertTrue(error!!.contains("AD"))
    }

    @Test
    fun `rangos solapados se detectan`() {
        val literales = listOf(literal("AD", 15.0, 20.0), literal("A", 14.0, 17.0))
        val error = ConfiguracionCalificacionViewModel.errorRangoLiterales("LITERAL", literales)
        assertNotNull(error)
        assertTrue(error!!.contains("solapan"))
    }

    @Test
    fun `letra vacia se reporta como sin letra`() {
        val literales = listOf(literal("", 20.0, 18.0))
        val error = ConfiguracionCalificacionViewModel.errorRangoLiterales("LITERAL", literales)
        assertNotNull(error)
        assertTrue(error!!.contains("(sin letra)"))
    }
}
