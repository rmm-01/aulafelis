/**
 * Tests para UsuariosViewModel.
 *
 * Casos cubiertos:
 *   - carga inicial: lista de usuarios + stats del endpoint
 *   - stats computadas: cuando endpoint de estadísticas falla, calcula desde lista local
 *   - error HTTP en carga inicial setea error
 *   - filtro por rol: listaFiltrada solo retorna usuarios del rol indicado
 *   - filtro por estado: listaFiltrada filtra activos/inactivos
 *   - filtro por búsqueda: match por nombre, DNI y correo
 *   - toggleEstado: éxito actualiza estado en lista local
 *   - toggleEstado: error HTTP no modifica estado y elimina del set toggleando
 *   - toggleEstado: segunda llamada ignorada si ya está en toggleando
 *   - cargarDetalle: éxito setea detalleUsuario
 *   - cargarDetalle: error HTTP no setea detalleUsuario
 *   - cerrarDetalle: limpia detalleUsuario sin alterar lista
 *   - isLoading true antes de resolver, false después
 *   - cargar recargable manualmente
 */
package com.aulafelis.app.ui.usuarios

import com.aulafelis.app.data.network.api.UsuariosApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.usuarios.CrearUsuarioRequest
import com.aulafelis.app.data.network.dto.usuarios.UsuarioDetalleDto
import com.aulafelis.app.data.network.dto.usuarios.UsuarioListItemDto
import com.aulafelis.app.data.network.dto.usuarios.UsuariosStatsDto
import com.aulafelis.app.data.network.dto.usuarios.SedeSimpleDto
import io.mockk.coEvery
import io.mockk.every
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import com.aulafelis.app.domain.model.Rol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi

@OptIn(ExperimentalCoroutinesApi::class)
class UsuariosViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: UsuariosApi
    private lateinit var sesion: com.aulafelis.app.core.session.Sesion
    private lateinit var viewModel: UsuariosViewModel

    private val director = UsuarioListItemDto(
        id = 1, dni = "12345678", nombreCompleto = "Juan Pérez",
        correo = "juan@aulafelis.test", rol = "Director", estado = true
    )
    private val profesor = UsuarioListItemDto(
        id = 2, dni = "87654321", nombreCompleto = "María López",
        correo = "maria@aulafelis.test", rol = "Profesor", estado = true
    )
    private val estudianteInactivo = UsuarioListItemDto(
        id = 3, dni = "11223344", nombreCompleto = "Pedro Ríos",
        correo = null, rol = "Estudiante", estado = false
    )
    private val statsDto = UsuariosStatsDto(
        total = 3, directores = 1, profesores = 1, estudiantes = 1
    )
    private val detalle = UsuarioDetalleDto(
        id = 1, dni = "12345678", nombreCompleto = "Juan Pérez",
        correo = "juan@aulafelis.test", telefono = "999000111",
        rol = "Director", estado = true
    )
    private val listaCompleta = listOf(director, profesor, estudianteInactivo)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        api = mockk(relaxed = true)
        sesion = mockk(relaxed = true)
        every { sesion.getRol() } returns "Director"
        coEvery { api.getEstadisticas() } returns RespuestaApi.exito(ApiResponse(success = true, data = statsDto))
        coEvery { api.listar(pageSize = 500) } returns RespuestaApi.exito(ApiResponse(success = true, data = listaCompleta))
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    // --- Carga inicial ---

    @Test
    fun `carga inicial trae lista y stats del endpoint`() = runTest {
        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.todos.size)
        assertNotNull(viewModel.uiState.value.stats)
        assertEquals(1, viewModel.uiState.value.statsEfectivas.directores)
        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `isLoading true antes de resolver false despues`() = runTest {
        viewModel = UsuariosViewModel(api, sesion)
        // Coroutine del init{} aún no corrió
        assertTrue(viewModel.uiState.value.isLoading)

        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `error HTTP en carga setea error y limpia lista`() = runTest {
        coEvery { api.listar(pageSize = 500) } returns RespuestaApi.error(500)

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.todos.isEmpty())
        assertFalse(viewModel.uiState.value.isLoading)
    }

    // --- Stats computadas ---

    @Test
    fun `stats computadas desde lista cuando endpoint estadisticas falla`() = runTest {
        coEvery { api.getEstadisticas() } returns RespuestaApi.error(404)

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        // stats field es null, statsEfectivas las computa desde 'todos'
        assertNull(viewModel.uiState.value.stats)
        val stats = viewModel.uiState.value.statsEfectivas
        assertEquals(3, stats.total)
        assertEquals(1, stats.directores)
        assertEquals(1, stats.profesores)
        assertEquals(1, stats.estudiantes)
    }

    // --- Filtros ---

    @Test
    fun `filtro por rol retorna solo usuarios del rol indicado`() = runTest {
        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.rolFiltro.value = "Profesor"
        testDispatcher.scheduler.advanceUntilIdle()

        val filtrada = viewModel.listaFiltrada.value
        assertEquals(1, filtrada.size)
        assertEquals("Profesor", filtrada[0].rol)
    }

    @Test
    fun `filtro por estado false retorna solo inactivos`() = runTest {
        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.estadoFiltro.value = false
        testDispatcher.scheduler.advanceUntilIdle()

        val filtrada = viewModel.listaFiltrada.value
        assertEquals(1, filtrada.size)
        assertFalse(filtrada[0].estado)
    }

    @Test
    fun `busqueda por nombre filtra correctamente`() = runTest {
        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.busqueda.value = "María"
        testDispatcher.scheduler.advanceUntilIdle()

        val filtrada = viewModel.listaFiltrada.value
        assertEquals(1, filtrada.size)
        assertEquals("María López", filtrada[0].nombreCompleto)
    }

    @Test
    fun `busqueda por DNI filtra correctamente`() = runTest {
        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.busqueda.value = "87654321"
        testDispatcher.scheduler.advanceUntilIdle()

        val filtrada = viewModel.listaFiltrada.value
        assertEquals(1, filtrada.size)
        assertEquals(2, filtrada[0].id)
    }

    // --- toggleEstado ---

    @Test
    fun `toggleEstado exitoso invierte estado en lista local`() = runTest {
        coEvery { api.toggleEstado("Director", 1, any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = Unit))

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(director)
        testDispatcher.scheduler.advanceUntilIdle()

        val actualizado = viewModel.uiState.value.todos.first { it.id == 1 }
        assertFalse(actualizado.estado) // era true, ahora false
        assertFalse(viewModel.uiState.value.toggleando.contains(1))
    }

    @Test
    fun `toggleEstado error HTTP no modifica estado y libera toggleando`() = runTest {
        coEvery { api.toggleEstado(any(), any(), any()) } returns
            RespuestaApi.error(500)

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.toggleEstado(director)
        testDispatcher.scheduler.advanceUntilIdle()

        val sinCambio = viewModel.uiState.value.todos.first { it.id == 1 }
        assertTrue(sinCambio.estado) // estado original intacto
        assertFalse(viewModel.uiState.value.toggleando.contains(1))
    }

    @Test
    fun `segunda llamada toggleEstado ignorada mientras esta en progreso`() = runTest {
        coEvery { api.toggleEstado(any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = Unit))

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        // Primera llamada: agrega id=1 a toggleando y lanza coroutine (aún no corre)
        viewModel.toggleEstado(director)
        assertTrue(viewModel.uiState.value.toggleando.contains(1))

        // Segunda llamada con mismo usuario: guard "if contains(id) return" la ignora
        viewModel.toggleEstado(director)

        // Avanzar — la API debe llamarse exactamente una vez (no dos)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { api.toggleEstado("Director", 1, any()) }
        assertFalse(viewModel.uiState.value.toggleando.contains(1))
    }

    // --- cargarDetalle ---

    @Test
    fun `cargarDetalle exitoso setea detalleUsuario`() = runTest {
        coEvery { api.getDetalle("Director", 1) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = detalle))

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarDetalle("Director", 1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.detalleUsuario)
        assertEquals("Juan Pérez", viewModel.uiState.value.detalleUsuario!!.nombreCompleto)
        assertFalse(viewModel.uiState.value.cargandoDetalle)
    }

    @Test
    fun `cargarDetalle error HTTP no setea detalleUsuario`() = runTest {
        coEvery { api.getDetalle(any(), any()) } returns
            RespuestaApi.error(404)

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargarDetalle("Director", 99)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.detalleUsuario)
        assertFalse(viewModel.uiState.value.cargandoDetalle)
    }

    // --- cerrarDetalle ---

    @Test
    fun `cerrarDetalle limpia detalleUsuario sin alterar lista`() = runTest {
        coEvery { api.getDetalle("Director", 1) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = detalle))

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cargarDetalle("Director", 1)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.detalleUsuario)

        viewModel.cerrarDetalle()

        assertNull(viewModel.uiState.value.detalleUsuario)
        assertEquals(3, viewModel.uiState.value.todos.size)
    }

    // --- cargar manual ---

    @Test
    fun `cargar manual recarga lista`() = runTest {
        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cargar()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3, viewModel.uiState.value.todos.size)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    // --- verificarDni ---

    @Test
    fun `verificarDni con DNI existente setea dniExiste true`() = runTest {
        coEvery { api.verificarDni("Profesor", "12345678", null) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = true))

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verificarDni("Profesor", "12345678")
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.dniExiste == true)
        assertFalse(viewModel.uiState.value.verificandoDni)
    }

    @Test
    fun `verificarDni con DNI menor a 8 dígitos limpia estado`() = runTest {
        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verificarDni("Profesor", "1234")

        assertNull(viewModel.uiState.value.dniExiste)
        assertFalse(viewModel.uiState.value.verificandoDni)
    }

    @Test
    fun `borrar un digito descarta la verificacion en curso del DNI anterior`() = runTest {
        coEvery { api.verificarDni(any(), any(), any()) } coAnswers {
            kotlinx.coroutines.delay(1_000)
            RespuestaApi.exito(ApiResponse(success = true, data = true))
        }

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verificarDni("Profesor", "12345678")
        testDispatcher.scheduler.runCurrent()
        viewModel.verificarDni("Profesor", "1234567")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.dniExiste)
        assertFalse(viewModel.uiState.value.verificandoDni)
    }

    // --- mensajeExito ---

    @Test
    fun `crear usuario exitoso setea mensajeExito`() = runTest {
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearUsuarioRequest(
            dni = "99887766", nombres = "Nuevo", apellidos = "Usuario",
            contrasena = "1234", rol = "Profesor"
        ))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Usuario creado", viewModel.uiState.value.mensajeExito)
    }

    @Test
    fun `limpiarMensajeExito limpia mensajeExito`() = runTest {
        coEvery { api.crear(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = Unit))

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crear(CrearUsuarioRequest(
            dni = "99887766", nombres = "Nuevo", apellidos = "Usuario",
            contrasena = "1234", rol = "Profesor"
        ))
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.mensajeExito)

        viewModel.limpiarMensajeExito()
        assertNull(viewModel.uiState.value.mensajeExito)
    }

    // --- sedes ---

    @Test
    fun `carga inicial trae lista de sedes`() = runTest {
        val sedes = listOf(SedeSimpleDto(1, "Sede Central"), SedeSimpleDto(2, "Sede Norte"))
        coEvery { api.getSedes() } returns RespuestaApi.exito(ApiResponse(success = true, data = sedes))

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.sedes.size)
        assertEquals("Sede Central", viewModel.uiState.value.sedes[0].nombre)
    }

    @Test
    fun `fallo en getSedes no impide carga de usuarios`() = runTest {
        coEvery { api.getSedes() } returns RespuestaApi.error(500)

        viewModel = UsuariosViewModel(api, sesion)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.sedes.isEmpty())
        assertEquals(3, viewModel.uiState.value.todos.size)
    }

    @Test
    fun `solo un Administrador puede asignar el rol Administrador (INV-S09)`() = runTest {
        viewModel = UsuariosViewModel(api, sesion)
        assertFalse(Rol.ADMINISTRADOR in viewModel.rolesAsignables)

        every { sesion.getRol() } returns Rol.ADMINISTRADOR
        assertTrue(Rol.ADMINISTRADOR in viewModel.rolesAsignables)
    }

    @Test
    fun `puedeEditar incluye a los cinco roles administrativos, Administrador incluido`() = runTest {
        viewModel = UsuariosViewModel(api, sesion)
        Rol.ADMINISTRATIVOS.forEach { rol ->
            every { sesion.getRol() } returns rol
            assertTrue(rol, viewModel.puedeEditar)
        }
        listOf(Rol.PROFESOR, Rol.ESTUDIANTE, Rol.APODERADO).forEach { rol ->
            every { sesion.getRol() } returns rol
            assertFalse(rol, viewModel.puedeEditar)
        }
    }
}
