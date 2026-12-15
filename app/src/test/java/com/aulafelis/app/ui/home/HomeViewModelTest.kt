/**
 * Tests para HomeViewModel.
 *
 * INV-PERM02 (crítico): verificación de permisos EXACTA — no por prefijo.
 *   "intranet/admin/cursos" ≠ "intranet/admin/cursosNuevo"
 *   Un item se muestra si y solo si su `vista` está en la lista exacta de permisos.
 *
 * Filtrado de menú:
 *   - Si nunca se cachearon capabilities (falló la carga) → menú vacío + menuError con reintento.
 *     NO se muestra el menú completo: cada pantalla abierta así responde 403.
 *   - Si hay capabilities cacheadas → filtrar candidatos por tieneCapability(item.capability) exacto
 *   - Una lista cacheada pero vacía es una respuesta legítima del backend → menú vacío, sin error
 *
 * Dashboard:
 *   - Solo se carga para roles en ROLES_DIRECTOR (Director, Promotor, CoordinadorAcademico)
 *   - Profesor/Estudiante/Apoderado no deben cargar estadísticas (llamada innecesaria)
 *
 * logout: limpia permisos en cache antes de llamar authRepository.logout()
 */
package com.aulafelis.app.ui.home

import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.data.network.dto.inicio.CalificacionPendienteProfesorDto
import com.aulafelis.app.data.network.dto.inicio.PlazoCalificacionProfesorDto
import com.aulafelis.app.data.network.dto.inicio.PlazoTareaEstudianteDto
import com.aulafelis.app.data.network.dto.inicio.TareaPendienteEstudianteDto
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.api.EventosCalendarioApi
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.NotificacionesApi
import com.aulafelis.app.data.network.api.ProfesorApi
import com.aulafelis.app.data.network.dto.profesor.ProfesorEstadisticasDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasDiaDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasSalonDto
import com.aulafelis.app.data.network.dto.asistencia.AsistenciaDiaProfesoresDto
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.repository.AsistenciaOfflineRepository
import com.aulafelis.app.domain.model.UserSession
import com.aulafelis.app.domain.repository.AuthRepository
import com.aulafelis.app.domain.repository.PermisosRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.aulafelis.app.data.network.RespuestaApi

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepository: AuthRepository
    private lateinit var permisosRepository: PermisosRepository
    private lateinit var sesion: Sesion
    private lateinit var asistenciaApi: AsistenciaApi
    private lateinit var notificacionesApi: NotificacionesApi
    private lateinit var mensajeriaApi: com.aulafelis.app.data.network.api.MensajeriaApi
    private lateinit var profesorApi: ProfesorApi
    private lateinit var eventosApi: EventosCalendarioApi
    private lateinit var horarioApi: HorarioApi
    private lateinit var asistenciaRepo: AsistenciaOfflineRepository
    private lateinit var rolRepository: com.aulafelis.app.domain.repository.RolRepository
    private lateinit var viewAsSessionHolder: com.aulafelis.app.core.session.ViewAsSessionHolder
    private lateinit var calificacionesApi: com.aulafelis.app.data.network.api.CalificacionesApi
    private lateinit var estudianteCursoApi: com.aulafelis.app.data.network.api.EstudianteCursoApi
    private lateinit var accesosRapidos: com.aulafelis.app.core.accesos.AccesosRapidos
    private lateinit var menuDelUsuario: MenuDelUsuario
    private lateinit var viewModel: HomeViewModel

    private val session = UserSession(
        token = "token-abc", rol = "Profesor",
        nombreCompleto = "Juan Pérez", entityId = 5, sedeId = 1
    )

    private val estadisticas = EstadisticasDiaDto(
        fecha = "2026-05-13", totalEstudiantes = 100,
        conEntrada = 80, asistenciasCompletas = 60,
        faltas = 20, porcentajeAsistencia = 80.0
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepository = mockk()
        permisosRepository = mockk(relaxed = true)
        sesion = mockk()
        asistenciaApi = mockk()
        notificacionesApi = mockk(relaxed = true)
        mensajeriaApi = mockk(relaxed = true)
        profesorApi = mockk(relaxed = true)
        eventosApi = mockk(relaxed = true)
        horarioApi = mockk(relaxed = true)
        asistenciaRepo = mockk(relaxed = true)
        rolRepository = mockk(relaxed = true)
        viewAsSessionHolder = mockk(relaxed = true)
        calificacionesApi = mockk(relaxed = true)
        estudianteCursoApi = mockk(relaxed = true)
        accesosRapidos = mockk(relaxed = true)
        menuDelUsuario = mockk(relaxed = true)

        every { authRepository.getSession() } returns session
        coEvery { authRepository.logout() } returns Result.success(Unit)
        every { sesion.getRol() } returns "Profesor"
        every { permisosRepository.necesitaRecargar() } returns false
        every { permisosRepository.getCapabilities() } returns emptyList()
        every { permisosRepository.hayCapabilitiesCargadas() } returns true
        every { permisosRepository.tieneCapability(any()) } returns false
        coEvery { asistenciaApi.getEstadisticasDia(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = estadisticas))
        coEvery { asistenciaApi.getAsistenciaDiaProfesores(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = AsistenciaDiaProfesoresDto()))
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    // --- Session ---

    @Test
    fun `session cargada desde authRepository al init`() = runTest {
        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(session, viewModel.session.value)
    }

    // --- Menú: filtrado por permisos (INV-PERM02) ---

    @Test
    fun `sin capabilities cacheadas deja el menu vacio y avisa`() = runTest {
        every { permisosRepository.hayCapabilitiesCargadas() } returns false

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        // Mostrar el menú completo aquí llevaba a 403 en cada pantalla: preferimos avisar.
        assertTrue(viewModel.menuItems.value.isEmpty())
        assertNotNull(viewModel.menuError.value)
    }

    @Test
    fun `capabilities cacheadas vacias dejan menu vacio sin error`() = runTest {
        // El backend respondió y este rol no tiene ninguna capability: no es un fallo.
        every { permisosRepository.hayCapabilitiesCargadas() } returns true
        every { permisosRepository.tieneCapability(any()) } returns false

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.menuItems.value.isEmpty())
        assertNull(viewModel.menuError.value)
    }

    @Test
    fun `reintentarMenu recarga y limpia el error cuando ya hay capabilities`() = runTest {
        every { permisosRepository.hayCapabilitiesCargadas() } returns false

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.menuError.value)

        // Segundo intento con la carga ya resuelta
        every { permisosRepository.hayCapabilitiesCargadas() } returns true
        every { permisosRepository.tieneCapability("CURSOS_PROFESOR_PAGE_VIEW") } returns true
        viewModel.reintentarMenu()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.menuError.value)
        assertTrue(viewModel.menuItems.value.any { it.capability == "CURSOS_PROFESOR_PAGE_VIEW" })
    }

    @Test
    fun `con permisos filtra items exactos (INV-PERM02)`() = runTest {
        every { permisosRepository.getCapabilities() } returns listOf("CURSOS_PROFESOR_PAGE_VIEW")
        every { permisosRepository.tieneCapability("CURSOS_PROFESOR_PAGE_VIEW") } returns true
        every { permisosRepository.tieneCapability(any()) } returns false

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        val items = viewModel.menuItems.value
        assertTrue(items.all { it.capability == "CURSOS_PROFESOR_PAGE_VIEW" })
    }

    @Test
    fun `permiso parcial no da acceso (INV-PERM02 no startsWith)`() = runTest {
        // "INTRANET" NO debe dar acceso a "CURSOS_VIEW" — exact match
        every { permisosRepository.getCapabilities() } returns listOf("INTRANET")
        every { permisosRepository.tieneCapability("INTRANET") } returns true
        every { permisosRepository.tieneCapability(any()) } returns false

        every { sesion.getRol() } returns "Director"
        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        val items = viewModel.menuItems.value
        assertTrue(items.none { it.capability == "CURSOS_VIEW" })
    }

    @Test
    fun `si necesitaRecargar llama cargarYCachear`() = runTest {
        every { permisosRepository.necesitaRecargar() } returns true
        coEvery { permisosRepository.cargarYCachear() } returns Result.success(emptyList())

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { permisosRepository.cargarYCachear() }
    }

    @Test
    fun `si no necesitaRecargar no llama cargarYCachear`() = runTest {
        every { permisosRepository.necesitaRecargar() } returns false

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { permisosRepository.cargarYCachear() }
    }

    // --- Dashboard: solo roles director ---

    @Test
    fun `director carga dashboard al init`() = runTest {
        every { sesion.getRol() } returns "Director"
        coEvery { asistenciaApi.getEstadisticasDia(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = estadisticas))
        coEvery { asistenciaApi.getAsistenciaDiaProfesores(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = AsistenciaDiaProfesoresDto(
                estadisticas = EstadisticasSalonDto(total = 18, asistio = 7, tardanza = 8, falta = 0, justificado = 0, pendiente = 3)
            )))

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.dashboard.value.statsEstudiantes)
        assertFalse(viewModel.dashboard.value.cargando)
    }

    @Test
    fun `profesor NO carga dashboard`() = runTest {
        every { sesion.getRol() } returns "Profesor"

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { asistenciaApi.getEstadisticasDia(any()) }
        assertNull(viewModel.dashboard.value.statsEstudiantes)
    }

    @Test
    fun `estudiante NO carga dashboard`() = runTest {
        every { sesion.getRol() } returns "Estudiante"
        every { sesion.getEntityId() } returns 1
        coEvery { asistenciaRepo.getMisAsistenciasEstudiante(any(), any(), any()) } returns Result.success(
            com.aulafelis.app.data.network.dto.asistencia.ResumenAsistenciaDto()
        )

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { asistenciaApi.getEstadisticasDia(any()) }
    }

    // --- logout ---

    @Test
    fun `logout limpia permisos y llama authRepository`() = runTest {
        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        var onDoneCalled = false
        viewModel.logout { onDoneCalled = true }
        testDispatcher.scheduler.advanceUntilIdle()

        verify { permisosRepository.limpiar() }
        coVerify { authRepository.logout() }
        coVerify { viewAsSessionHolder.salir() }
        assertTrue(onDoneCalled)
    }

    // --- Profesor dashboard ---

    @Test
    fun `profesor carga profesorDashboard al init`() = runTest {
        every { sesion.getRol() } returns "Profesor"
        coEvery { profesorApi.getEstadisticas() } returns RespuestaApi.exito(
            ApiResponse(success = true, data = ProfesorEstadisticasDto(
                totalEstudiantes = 30, estudiantesActivos = 28, estudiantesInactivos = 2,
                totalSalones = 3, salonesComoTutor = 1
            ))
        )

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.profesorDashboard.value.estadisticas)
        assertEquals(30, viewModel.profesorDashboard.value.estadisticas!!.totalEstudiantes)
        assertFalse(viewModel.profesorDashboard.value.cargando)
    }

    @Test
    fun `director NO carga profesorDashboard`() = runTest {
        every { sesion.getRol() } returns "Director"
        coEvery { asistenciaApi.getEstadisticasDia(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = estadisticas))
        coEvery { asistenciaApi.getAsistenciaDiaProfesores(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = AsistenciaDiaProfesoresDto()))

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { profesorApi.getEstadisticas() }
        assertNull(viewModel.profesorDashboard.value.estadisticas)
    }

    // ─── Widgets de Inicio: pendientes ────────────────────────────────────────

    @Test
    fun `profesor ve primero lo que esta por congelarse y luego lo que falta calificar`() = runTest {
        coEvery { calificacionesApi.getPorCongelarse() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(
            PlazoCalificacionProfesorDto(evaluacionId = 1, titulo = "Examen 1", cursoNombre = "Mate", fechaLimiteEdicion = "2026-11-14T23:59:00", horarioId = 7)
        )))
        coEvery { calificacionesApi.getPendientes() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(
            CalificacionPendienteProfesorDto(calificacionId = 2, titulo = "Tarea 3", cursoNombre = "Mate", horarioId = 7, numeroSemana = 4, totalEstudiantes = 30, sinNota = 12)
        )))

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        val items = viewModel.pendientes.value.items
        assertEquals(listOf("Examen 1", "Tarea 3"), items.map { it.titulo })
        assertTrue(items[0].urgente)
        assertEquals("La edición cierra el 14/11/2026", items[0].detalle)
        assertEquals("12 de 30 sin nota · Semana 4", items[1].detalle)
    }

    @Test
    fun `estudiante une pendientes y por vencer sin duplicar y marca vista solo las nuevas`() = runTest {
        every { sesion.getRol() } returns Rol.ESTUDIANTE
        every { sesion.getEntityId() } returns 20
        coEvery { asistenciaRepo.getMisAsistenciasEstudiante(any(), any(), any()) } returns Result.failure(Exception("sin red"))
        coEvery { estudianteCursoApi.getMisTareasPendientes() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(
            TareaPendienteEstudianteDto(tareaId = 10, titulo = "Ensayo", cursoNombre = "Lengua", fechaLimite = null, horarioId = 3, esNueva = true),
            TareaPendienteEstudianteDto(tareaId = 11, titulo = "Maqueta", cursoNombre = "Arte", fechaLimite = "2026-11-12T18:00:00", horarioId = 4)
        )))
        coEvery { estudianteCursoApi.getMisTareasPorVencer() } returns RespuestaApi.exito(ApiResponse(success = true, data = listOf(
            PlazoTareaEstudianteDto(tareaId = 11, titulo = "Maqueta", cursoNombre = "Arte", fechaLimite = "2026-11-12T18:00:00", horarioId = 4)
        )))

        viewModel = HomeViewModel(authRepository, permisosRepository, sesion, asistenciaApi, notificacionesApi, mensajeriaApi, profesorApi, eventosApi, horarioApi, asistenciaRepo, rolRepository, viewAsSessionHolder, calificacionesApi, estudianteCursoApi, accesosRapidos, menuDelUsuario)
        testDispatcher.scheduler.advanceUntilIdle()

        val items = viewModel.pendientes.value.items
        assertEquals(listOf(11, 10), items.map { it.tareaId })
        assertTrue(items[0].urgente)
        assertEquals("Sin fecha límite", items[1].detalle)

        viewModel.marcarVista(items[0]) // no es nueva: no llama
        viewModel.marcarVista(items[1])
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { estudianteCursoApi.marcarTareaVista(any()) }
        coVerify { estudianteCursoApi.marcarTareaVista(10) }
        assertFalse(viewModel.pendientes.value.items.first { it.tareaId == 10 }.esNueva)
    }
}
