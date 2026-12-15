/**
 * Tests para ContenidoCursoViewModel.
 *
 * Lógica crítica:
 *   - cargar(): usa contenidoApi si Profesor, estudianteApi si Estudiante.
 *     esProfesor=true se deriva del rol del token, no de un parámetro externo.
 *
 *   - crearContenido(): solo Profesor. En éxito actualiza contenido en estado.
 *
 *   - guardarSemana(): cierra semanaEditando en éxito, dispara recargar().
 *
 *   - guardarTarea(): crea (POST) si tareaDialog.tarea==null, edita (PUT) si no.
 *     Guard: si tareaDialog==null, no hace nada.
 *
 *   - eliminarTarea / eliminarArchivoSemana / eliminarArchivoTarea: en éxito
 *     disparan recargar(); en error setean errorGuardado.
 *
 *   - verEntregas(): guard si contenido==null (no llama API).
 *
 *   - Diálogos: abrirEditorSemana/cerrarEditorSemana, abrirDialogTarea/cerrarDialogTarea,
 *     cerrarEntregas, limpiarError — solo mutaciones de estado local, sin API.
 */
package com.aulafelis.app.ui.contenido

import com.aulafelis.app.core.session.SesionEfectiva
import com.aulafelis.app.data.network.api.BlobStorageApi
import com.aulafelis.app.data.network.api.ContenidoCursoApi
import com.aulafelis.app.data.network.api.EstudianteContenidoApi
import com.aulafelis.app.data.network.api.GrupoContenidoApi
import com.aulafelis.app.data.network.api.EstudianteCursoApi
import com.aulafelis.app.data.network.dto.common.ApiResponse
import com.aulafelis.app.data.network.dto.contenido.*
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import com.aulafelis.app.core.archivos.LectorArchivos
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
import com.aulafelis.app.data.network.RespuestaApi

@OptIn(ExperimentalCoroutinesApi::class)
class ContenidoCursoViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var contenidoApi: ContenidoCursoApi
    private lateinit var estudianteApi: EstudianteContenidoApi
    private lateinit var blobApi: BlobStorageApi
    private lateinit var sesionEfectiva: SesionEfectiva
    private lateinit var grupoApi: GrupoContenidoApi
    private lateinit var estudianteCursoApi: EstudianteCursoApi
    private val lectorArchivos: LectorArchivos = mockk(relaxed = true)
    private val calificacionesApi: com.aulafelis.app.data.network.api.CalificacionesApi = mockk(relaxed = true)
    private lateinit var viewModel: ContenidoCursoViewModel

    private val semana = CursoContenidoSemanaDto(id = 10, numeroSemana = 1, titulo = "Semana 1")
    private val tarea = CursoContenidoTareaDto(id = 20, titulo = "Tarea 1")
    private val contenido = CursoContenidoDetalleDto(
        id = 1, horarioId = 5, numeroSemanas = 4, estado = true,
        cursoNombre = "Matemáticas", salonDescripcion = "3° A",
        semanas = listOf(semana.copy(tareas = listOf(tarea)))
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        contenidoApi      = mockk(relaxed = true)
        estudianteApi     = mockk(relaxed = true)
        blobApi           = mockk(relaxed = true)
        sesionEfectiva      = mockk(relaxed = true)
        grupoApi          = mockk(relaxed = true)
        estudianteCursoApi = mockk(relaxed = true)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    private fun buildViewModel() = ContenidoCursoViewModel(contenidoApi, estudianteApi, blobApi, sesionEfectiva, grupoApi, estudianteCursoApi, lectorArchivos, calificacionesApi, com.aulafelis.app.data.repository.CacheRespuestas(io.mockk.mockk(relaxed = true)))

    // ─── cargar() ────────────────────────────────────────────────────────────

    @Test
    fun `cargar con rol Profesor llama contenidoApi`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.esProfesor)
        assertEquals(contenido, viewModel.uiState.value.contenido)
        assertFalse(viewModel.uiState.value.isLoading)
        coVerify { contenidoApi.getContenidoProfesor(5) }
    }

    @Test
    fun `cargar con rol Estudiante llama estudianteApi`() = runTest {
        every { sesionEfectiva.rol() } returns "Estudiante"
        coEvery { estudianteApi.getContenidoEstudiante(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.esProfesor)
        assertEquals(contenido, viewModel.uiState.value.contenido)
        coVerify { estudianteApi.getContenidoEstudiante(5) }
    }

    @Test
    fun `cargar con rol Estudiante setea miEstudianteId desde el token`() = runTest {
        every { sesionEfectiva.rol() } returns "Estudiante"
        every { sesionEfectiva.entityId() } returns 42
        coEvery { estudianteApi.getContenidoEstudiante(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(42, viewModel.uiState.value.miEstudianteId)
    }

    @Test
    fun `cargar con rol Profesor deja miEstudianteId en null`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        every { sesionEfectiva.entityId() } returns 42
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.miEstudianteId)
    }

    @Test
    fun `cargar con error HTTP setea error en estado`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(any()) } returns
            RespuestaApi.error(500)

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    // ─── crearContenido() ────────────────────────────────────────────────────

    @Test
    fun `crearContenido exitoso actualiza contenido en estado`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))
        coEvery { contenidoApi.crearContenido(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearContenido(4)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(contenido, viewModel.uiState.value.contenido)
        assertFalse(viewModel.uiState.value.guardando)
    }

    @Test
    fun `crearContenido con error setea errorGuardado`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = null))
        coEvery { contenidoApi.crearContenido(any()) } returns
            RespuestaApi.error(400)

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearContenido(4)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
        assertFalse(viewModel.uiState.value.guardando)
    }

    // ─── guardarSemana() ─────────────────────────────────────────────────────

    @Test
    fun `guardarSemana exitoso cierra editor y recarga`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { contenidoApi.actualizarSemana(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = semana))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirEditorSemana(semana)
        assertNotNull(viewModel.uiState.value.semanaEditando)

        viewModel.guardarSemana(10, "Nuevo título", null, null)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.semanaEditando)
        assertFalse(viewModel.uiState.value.guardando)
    }

    // ─── guardarTarea() ──────────────────────────────────────────────────────

    @Test
    fun `guardarTarea sin dialog activo no llama API`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        viewModel = buildViewModel()

        viewModel.guardarTarea("título", null, null, false)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { contenidoApi.crearTarea(any(), any()) }
        coVerify(exactly = 0) { contenidoApi.actualizarTarea(any(), any()) }
    }

    @Test
    fun `guardarTarea nueva llama crearTarea`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { contenidoApi.crearTarea(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = tarea))
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogTarea(semana.id)
        viewModel.guardarTarea("Nueva tarea", null, null, false)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { contenidoApi.crearTarea(10, any()) }
        assertNull(viewModel.uiState.value.tareaDialog)
    }

    @Test
    fun `guardarTarea existente llama actualizarTarea`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { contenidoApi.actualizarTarea(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = tarea))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogTarea(semana.id, tarea)
        viewModel.guardarTarea("Título editado", null, null, false)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { contenidoApi.actualizarTarea(20, any()) }
    }

    // ─── eliminarTarea() ─────────────────────────────────────────────────────

    @Test
    fun `eliminarTarea exitoso recarga contenido`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { contenidoApi.eliminarTarea(20) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = Unit))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminarTarea(20)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 2) { contenidoApi.getContenidoProfesor(5) }
    }

    @Test
    fun `eliminarTarea con error setea errorGuardado`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { contenidoApi.eliminarTarea(any()) } returns
            RespuestaApi.error(404)

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminarTarea(20)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    // ─── verEntregas() ───────────────────────────────────────────────────────

    @Test
    fun `verEntregas sin contenido cargado no llama API`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        viewModel = buildViewModel()

        viewModel.verEntregas()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { contenidoApi.getArchivosEstudiantes(any()) }
    }

    @Test
    fun `verEntregas exitoso popula entregasDialog`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        val entregas = listOf(SemanaEstudianteArchivosDto(semanaId = 10, numeroSemana = 1))
        coEvery { contenidoApi.getArchivosEstudiantes(1) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = entregas))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verEntregas()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(entregas, viewModel.uiState.value.entregasDialog)
        assertFalse(viewModel.uiState.value.cargandoEntregas)
    }

    // ─── Estado local (sin API) ───────────────────────────────────────────────

    @Test
    fun `cerrarEditorSemana limpia semanaEditando y errorGuardado`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        viewModel = buildViewModel()

        viewModel.abrirEditorSemana(semana)
        viewModel.cerrarEditorSemana()

        assertNull(viewModel.uiState.value.semanaEditando)
        assertNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `cerrarDialogTarea limpia tareaDialog`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        viewModel = buildViewModel()

        viewModel.abrirDialogTarea(semana.id, tarea)
        assertNotNull(viewModel.uiState.value.tareaDialog)

        viewModel.cerrarDialogTarea()
        assertNull(viewModel.uiState.value.tareaDialog)
    }

    @Test
    fun `verEntregasTarea exitoso popula entregasTareaDialog`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        val entregas = listOf(EstudianteTareaArchivosGroupDto(estudianteId = 1, estudianteNombre = "Ana"))
        coEvery { contenidoApi.getArchivosTareaEstudiantes(99) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = entregas))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verEntregasTarea(99)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(entregas, viewModel.uiState.value.entregasTareaDialog)
        assertFalse(viewModel.uiState.value.cargandoEntregas)
    }

    @Test
    fun `verEntregasTarea error HTTP deja entregasTareaDialog null`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { contenidoApi.getArchivosTareaEstudiantes(99) } returns
            RespuestaApi.error(500)

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verEntregasTarea(99)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.entregasTareaDialog)
        assertFalse(viewModel.uiState.value.cargandoEntregas)
    }

    @Test
    fun `cerrarEntregas limpia entregasTareaDialog`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        val entregas = listOf(EstudianteTareaArchivosGroupDto(estudianteId = 1, estudianteNombre = "Ana"))
        coEvery { contenidoApi.getArchivosTareaEstudiantes(99) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = entregas))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.verEntregasTarea(99)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cerrarEntregas()
        assertNull(viewModel.uiState.value.entregasTareaDialog)
    }

    @Test
    fun `limpiarError borra errorGuardado`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(any()) } returns
            RespuestaApi.error(500)

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.limpiarError()
        assertNull(viewModel.uiState.value.errorGuardado)
    }

    // ─── Grupos ──────────────────────────────────────────────────────────────

    @Test
    fun `verGrupos profesor exitoso popula gruposDialog`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        val grupos = GruposResumenDto(cursoContenidoId = 1, grupos = listOf(
            GrupoContenidoDto(id = 1, nombre = "Grupo A")
        ))
        coEvery { grupoApi.getGrupos(1) } returns RespuestaApi.exito(ApiResponse(success = true, data = grupos))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verGrupos()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.gruposDialog)
        assertEquals(1, viewModel.uiState.value.gruposDialog!!.grupos.size)
    }

    @Test
    fun `verGrupos sin contenido no llama API`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        viewModel = buildViewModel()

        viewModel.verGrupos()
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { grupoApi.getGrupos(any()) }
    }

    @Test
    fun `crearGrupo exitoso recarga grupos`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { grupoApi.crearGrupo(any()) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = GrupoContenidoDto(id = 2, nombre = "Grupo B"))
        )
        coEvery { grupoApi.getGrupos(1) } returns RespuestaApi.exito(
            ApiResponse(success = true, data = GruposResumenDto())
        )

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.crearGrupo("Grupo B")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.guardando)
        coVerify { grupoApi.crearGrupo(any()) }
    }

    @Test
    fun `eliminarGrupo HTTP error setea errorGuardado`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { grupoApi.eliminarGrupo(1) } returns RespuestaApi.error(400)

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.eliminarGrupo(1)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
    }

    @Test
    fun `cerrarGrupos limpia gruposDialog`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        viewModel = buildViewModel()

        viewModel.cerrarGrupos()
        assertNull(viewModel.uiState.value.gruposDialog)
        assertNull(viewModel.uiState.value.errorGrupos)
    }

    // ─── validación minDate tarea ──────────────────────────────────────────

    @Test
    fun `guardarTarea nueva con fecha pasada setea error sin llamar API`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogTarea(semana.id)
        viewModel.guardarTarea("Tarea test", null, "2020-01-01", false)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorGuardado)
        assertTrue(viewModel.uiState.value.errorGuardado!!.contains("anterior"))
        coVerify(exactly = 0) { contenidoApi.crearTarea(any(), any()) }
    }

    @Test
    fun `guardarTarea editando con fecha pasada permite guardar`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { contenidoApi.actualizarTarea(any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = tarea))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.abrirDialogTarea(semana.id, tarea)
        viewModel.guardarTarea("Editada", null, "2020-01-01", false)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { contenidoApi.actualizarTarea(20, any()) }
    }

    @Test
    fun `verGrupos estudiante usa estudianteCursoApi`() = runTest {
        every { sesionEfectiva.rol() } returns "Estudiante"
        coEvery { estudianteApi.getContenidoEstudiante(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        val grupos = GruposResumenDto(cursoContenidoId = 1, grupos = listOf(
            GrupoContenidoDto(id = 1, nombre = "Grupo A")
        ))
        coEvery { estudianteCursoApi.getGrupos(5) } returns RespuestaApi.exito(ApiResponse(success = true, data = grupos))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.verGrupos()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.gruposDialog)
        coVerify(exactly = 0) { grupoApi.getGrupos(any()) }
        coVerify { estudianteCursoApi.getGrupos(5) }
    }

    // ─── Mi entrega (Estudiante) ──────────────────────────────────────────────

    private fun miArchivo(publicado: Boolean) = EstudianteTareaArchivoDto(
        id = 99, estudianteId = 42, estudianteNombre = "Ana", nombreArchivo = "ensayo.pdf",
        urlArchivo = "https://blob/ensayo.pdf", publicado = publicado
    )

    @Test
    fun `estudiante carga su entrega de cada tarea tras el contenido`() = runTest {
        every { sesionEfectiva.rol() } returns "Estudiante"
        coEvery { estudianteApi.getContenidoEstudiante(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { estudianteApi.getMisArchivosTarea(tarea.id) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = listOf(miArchivo(publicado = true))))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(99), viewModel.uiState.value.misEntregas?.get(tarea.id)?.map { it.id })
    }

    @Test
    fun `profesor no carga entregas propias`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.misEntregas)
        coVerify(exactly = 0) { estudianteApi.getMisArchivosTarea(any()) }
    }

    @Test
    fun `estadoEntrega solo cuenta archivos publicados y respeta la fecha limite`() {
        val hoy = kotlinx.datetime.LocalDate(2026, 11, 11)
        assertNull(estadoEntrega("2026-11-20T23:59:00", null, hoy))
        assertEquals(EstadoEntrega.ENTREGADA, estadoEntrega("2026-11-01", listOf(miArchivo(publicado = true)), hoy))
        assertEquals(EstadoEntrega.VENCIDA, estadoEntrega("2026-11-01", listOf(miArchivo(publicado = false)), hoy))
        assertEquals(EstadoEntrega.PENDIENTE, estadoEntrega("2026-11-11T23:59:00", emptyList(), hoy))
        assertEquals(EstadoEntrega.PENDIENTE, estadoEntrega(null, emptyList(), hoy))
    }

    // ─── Publicación ─────────────────────────────────────────────────────────

    @Test
    fun `cambiarPublicacion del profesor usa la ruta del tipo y recarga`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { contenidoApi.cambiarPublicacion(any(), any(), any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = kotlinx.serialization.json.JsonNull))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cambiarPublicacion(ContenidoCursoViewModel.Publicable.ARCHIVO_TAREA, 7, publicado = false)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { contenidoApi.cambiarPublicacion("tarea-archivo", 7, CambiarPublicacionRequest(false)) }
        coVerify(exactly = 2) { contenidoApi.getContenidoProfesor(5) }
    }

    @Test
    fun `cambiarPublicacion de mi entrega va al endpoint del estudiante`() = runTest {
        every { sesionEfectiva.rol() } returns "Estudiante"
        coEvery { estudianteApi.getContenidoEstudiante(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { estudianteApi.cambiarPublicacionArchivoTarea(99, CambiarPublicacionRequest(true)) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = miArchivo(publicado = true)))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.cambiarPublicacion(ContenidoCursoViewModel.Publicable.MI_ENTREGA, 99, publicado = true)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { estudianteApi.cambiarPublicacionArchivoTarea(99, CambiarPublicacionRequest(true)) }
        coVerify(exactly = 0) { contenidoApi.cambiarPublicacion(any(), any(), any()) }
    }

    // ─── Nueva evaluación ────────────────────────────────────────────────────

    @Test
    fun `errorEvaluacion valida titulo, rango de peso, cupo y fecha`() {
        assertEquals("Indica un título", errorEvaluacion(" ", 20, "2026-11-11", 1.0))
        assertEquals("El peso debe estar entre 1 y 100 %", errorEvaluacion("Ex", 0, "2026-11-11", 1.0))
        assertEquals("El peso supera lo que queda disponible del curso (30 %)", errorEvaluacion("Ex", 31, "2026-11-11", 0.30))
        assertEquals("Fecha inválida (usa AAAA-MM-DD)", errorEvaluacion("Ex", 30, "11/11/2026", 0.30))
        assertNull(errorEvaluacion("Ex", 30, "2026-11-11", 0.30))
        assertNull(errorEvaluacion("Ex", 30, "2026-11-11", null))
    }

    @Test
    fun `crearEvaluacion manda el peso como fraccion y recarga`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { calificacionesApi.getCupoPeso(contenido.id) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = com.aulafelis.app.data.network.dto.calificaciones.CupoPesoDto(0.6, 0.4)))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirNuevaEvaluacion(contenido.semanas.first())
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0.4, viewModel.uiState.value.evaluacionDialog?.cupoRestante!!, 0.0)

        coEvery { calificacionesApi.crearCalificacion(any()) } returns RespuestaApi.exito(ApiResponse(success = true, data = null))
        viewModel.crearEvaluacion("Examen 1", "Examen", 25, "2026-11-20", esGrupal = false, tareaId = tarea.id)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify {
            calificacionesApi.crearCalificacion(match {
                it.peso == 0.25 && it.tareaId == tarea.id && it.cursoContenidoId == contenido.id && it.tipo == "Examen"
            })
        }
        assertNull(viewModel.uiState.value.evaluacionDialog)
    }

    @Test
    fun `crearEvaluacion que excede el cupo no llama al backend`() = runTest {
        every { sesionEfectiva.rol() } returns "Profesor"
        coEvery { contenidoApi.getContenidoProfesor(5) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = contenido))
        coEvery { calificacionesApi.getCupoPeso(any()) } returns
            RespuestaApi.exito(ApiResponse(success = true, data = com.aulafelis.app.data.network.dto.calificaciones.CupoPesoDto(0.9, 0.1)))

        viewModel = buildViewModel()
        viewModel.cargar(5)
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.abrirNuevaEvaluacion(contenido.semanas.first())
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.crearEvaluacion("Examen 1", "Examen", 20, "2026-11-20", esGrupal = false, tareaId = null)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { calificacionesApi.crearCalificacion(any()) }
        assertNotNull(viewModel.uiState.value.errorGuardado)
    }
}
