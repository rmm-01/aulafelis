package com.aulafelis.app.ui.home

import com.aulafelis.app.core.accesos.elegirAccesosRapidos
import com.aulafelis.app.core.accesos.AccesosRapidos
import kotlinx.datetime.number
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.core.session.ViewAsSessionHolder
import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.api.EventosCalendarioApi
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.MensajeriaApi
import com.aulafelis.app.data.network.api.NotificacionesApi
import com.aulafelis.app.data.network.api.ProfesorApi
import com.aulafelis.app.data.network.dto.horario.HorarioHoyItemDto
import com.aulafelis.app.data.network.dto.profesor.ProfesorEstadisticasDto
import com.aulafelis.app.data.network.dto.sistema.EventoCalendarioDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasDiaDto
import com.aulafelis.app.data.network.dto.asistencia.EstadisticasSalonDto
import com.aulafelis.app.data.network.dto.asistencia.HijoApoderadoDto
import com.aulafelis.app.data.network.dto.asistencia.ResumenAsistenciaDto
import com.aulafelis.app.data.repository.AsistenciaOfflineRepository
import com.aulafelis.app.domain.model.Rol
import com.aulafelis.app.domain.model.UserSession
import com.aulafelis.app.domain.repository.AuthRepository
import com.aulafelis.app.domain.repository.PermisosRepository
import com.aulafelis.app.domain.repository.RolRepository
import com.aulafelis.app.ui.foro.FORO_PREFIX
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import com.aulafelis.app.data.network.api.CalificacionesApi
import com.aulafelis.app.data.network.api.EstudianteCursoApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.aulafelis.app.core.util.DateFormatters
import kotlinx.datetime.LocalDate

data class DashboardState(
    val cargando: Boolean = false,
    val statsEstudiantes: EstadisticasDiaDto? = null,
    val statsProfesores: EstadisticasSalonDto? = null
)

data class ProfesorDashboardState(
    val cargando: Boolean = false,
    val estadisticas: ProfesorEstadisticasDto? = null
)

data class MiAsistenciaState(
    val cargando: Boolean = false,
    val resumen: ResumenAsistenciaDto? = null,
    val nombreHijo: String? = null
)

data class EventosState(
    val cargando: Boolean = false,
    val eventos: List<EventoCalendarioDto> = emptyList()
)

data class HorarioHoyState(
    val cargando: Boolean = false,
    val clases: List<HorarioHoyItemDto> = emptyList()
)

/**
 * Un pendiente del widget de Inicio, ya armado para pintar: evaluaciones por calificar (Profesor)
 * o tareas por entregar (Estudiante). [urgente] = plazo en los próximos días según el backend.
 */
data class PendienteInicio(
    val titulo: String,
    val cursoNombre: String,
    val detalle: String,
    val horarioId: Int,
    val urgente: Boolean = false,
    val esNueva: Boolean = false,
    // Solo tareas del estudiante: al abrirla se marca como vista.
    val tareaId: Int? = null
)

data class PendientesInicioState(
    val cargando: Boolean = false,
    val items: List<PendienteInicio> = emptyList()
)

class HomeViewModel(
    private val authRepository: AuthRepository,
    private val permisosRepository: PermisosRepository,
    private val sesion: Sesion,
    private val asistenciaApi: AsistenciaApi,
    private val notificacionesApi: NotificacionesApi,
    private val mensajeriaApi: MensajeriaApi,
    private val profesorApi: ProfesorApi,
    private val eventosApi: EventosCalendarioApi,
    private val horarioApi: HorarioApi,
    private val asistenciaRepo: AsistenciaOfflineRepository,
    private val rolRepository: RolRepository,
    private val viewAsSessionHolder: ViewAsSessionHolder,
    private val calificacionesApi: CalificacionesApi,
    private val estudianteCursoApi: EstudianteCursoApi,
    private val accesosRapidos: AccesosRapidos,
    private val menuDelUsuario: MenuDelUsuario
) : ViewModel() {

    private val _session = MutableStateFlow<UserSession?>(null)
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    private val _menuItems = MutableStateFlow<List<MenuItem>>(emptyList())
    val menuItems: StateFlow<List<MenuItem>> = _menuItems.asStateFlow()

    private val _menuError = MutableStateFlow<String?>(null)
    val menuError: StateFlow<String?> = _menuError.asStateFlow()

    private val _dashboard = MutableStateFlow(DashboardState())
    val dashboard: StateFlow<DashboardState> = _dashboard.asStateFlow()

    private val _profesorDashboard = MutableStateFlow(ProfesorDashboardState())
    val profesorDashboard: StateFlow<ProfesorDashboardState> = _profesorDashboard.asStateFlow()

    private val _miAsistencia = MutableStateFlow(MiAsistenciaState())
    val miAsistencia: StateFlow<MiAsistenciaState> = _miAsistencia.asStateFlow()

    private val _eventos = MutableStateFlow(EventosState())
    val eventos: StateFlow<EventosState> = _eventos.asStateFlow()

    private val _horarioHoy = MutableStateFlow(HorarioHoyState())
    val horarioHoy: StateFlow<HorarioHoyState> = _horarioHoy.asStateFlow()

    private val _pendientes = MutableStateFlow(PendientesInicioState())
    val pendientes: StateFlow<PendientesInicioState> = _pendientes.asStateFlow()

    init {
        _session.value = authRepository.getSession()
        cargarMenu()
        cargarWidgetsDelRol()
    }

    private fun cargarWidgetsDelRol() {
        val rol = sesion.getRol() ?: ""
        if (rol in ROLES_DIRECTOR) cargarDashboard()
        if (rol == Rol.PROFESOR) cargarProfesorDashboard()
        // `mi-horario-hoy` resuelve Profesor y Estudiante desde el token.
        if (rol == Rol.PROFESOR || rol == Rol.ESTUDIANTE) {
            cargarHorarioHoy()
            cargarPendientes(rol)
        }
        if (rol == Rol.ESTUDIANTE || rol == Rol.APODERADO) cargarMiAsistencia()
        cargarEventos()
    }

    private fun cargarPendientes(rol: String) {
        _pendientes.value = PendientesInicioState(cargando = true)
        viewModelScope.launch {
            val items = try {
                if (rol == Rol.PROFESOR) pendientesProfesor() else pendientesEstudiante()
            } catch (e: Exception) {
                Log.w("HomeVM", "Error cargando pendientes de inicio", e)
                emptyList()
            }
            _pendientes.value = PendientesInicioState(items = items)
        }
    }

    // Lo que se cierra pronto va primero: una evaluación congelada ya no se puede corregir.
    private suspend fun pendientesProfesor(): List<PendienteInicio> = coroutineScope {
        val porCongelar = async { calificacionesApi.getPorCongelarse() }
        val sinNota = async { calificacionesApi.getPendientes() }
        val urgentes = porCongelar.await().body()?.data.orEmpty().map {
            PendienteInicio(
                titulo = it.titulo,
                cursoNombre = it.cursoNombre,
                detalle = "La edición cierra el ${DateFormatters.aDisplay(it.fechaLimiteEdicion)}",
                horarioId = it.horarioId,
                urgente = true
            )
        }
        val pendientes = sinNota.await().body()?.data.orEmpty().map {
            PendienteInicio(
                titulo = it.titulo,
                cursoNombre = it.cursoNombre,
                detalle = "${it.sinNota} de ${it.totalEstudiantes} sin nota · Semana ${it.numeroSemana}",
                horarioId = it.horarioId
            )
        }
        urgentes + pendientes
    }

    // `por-vencer` es un subconjunto de `pendientes` con plazo cercano: se marca urgente y sube.
    private suspend fun pendientesEstudiante(): List<PendienteInicio> = coroutineScope {
        val porVencer = async { estudianteCursoApi.getMisTareasPorVencer() }
        val pendientes = async { estudianteCursoApi.getMisTareasPendientes() }
        val urgentes = porVencer.await().body()?.data.orEmpty().associateBy { it.tareaId }
        val items = pendientes.await().body()?.data.orEmpty().map {
            PendienteInicio(
                titulo = it.titulo,
                cursoNombre = it.cursoNombre,
                detalle = it.fechaLimite?.let { f -> "Entrega hasta el ${DateFormatters.aDisplay(f)}" } ?: "Sin fecha límite",
                horarioId = it.horarioId,
                urgente = it.tareaId in urgentes,
                esNueva = it.esNueva,
                tareaId = it.tareaId
            )
        }
        val soloPorVencer = urgentes.values.filter { u -> items.none { it.tareaId == u.tareaId } }.map {
            PendienteInicio(
                titulo = it.titulo,
                cursoNombre = it.cursoNombre,
                detalle = "Entrega hasta el ${DateFormatters.aDisplay(it.fechaLimite)}",
                horarioId = it.horarioId,
                urgente = true,
                tareaId = it.tareaId
            )
        }
        (items + soloPorVencer).sortedByDescending { it.urgente }
    }

    /** El estudiante abrió una tarea "Nueva": se avisa al backend y se quita la etiqueta local. */
    fun marcarVista(item: PendienteInicio) {
        val tareaId = item.tareaId ?: return
        if (!item.esNueva) return
        _pendientes.value = _pendientes.value.copy(
            items = _pendientes.value.items.map { if (it.tareaId == tareaId) it.copy(esNueva = false) else it }
        )
        viewModelScope.launch {
            try {
                estudianteCursoApi.marcarTareaVista(tareaId)
            } catch (e: Exception) {
                Log.w("HomeVM", "Error marcando tarea vista", e)
            }
        }
    }

    /** Reintento manual desde Home cuando la carga de permisos falló. */
    fun reintentarMenu() = cargarMenu()

    private fun cargarMenu() {
        viewModelScope.launch {
            _menuError.value = null
            if (permisosRepository.necesitaRecargar()) {
                // cargarYCachear no lanza: devuelve Result. Un try/catch aquí nunca se dispararía.
                permisosRepository.cargarYCachear().onFailure {
                    Log.w("HomeVM", "Error recargando permisos", it)
                }
            }
            val rol = sesion.getRol() ?: ""
            val esDirector = rol in ROLES_DIRECTOR

            // Sin capabilities cacheadas no se sabe qué puede hacer el usuario. Mostrar el menú
            // completo (lo que hacía antes) lleva a un 403 en cada pantalla que abra; es preferible
            // decirlo y ofrecer reintento.
            if (!permisosRepository.hayCapabilitiesCargadas()) {
                Log.w("HomeVM", "Sin capabilities cacheadas, menú no disponible")
                _menuItems.value = emptyList()
                _menuError.value = "No pudimos cargar tus permisos. Revisa tu conexión e inténtalo de nuevo."
                return@launch
            }

            val itemsFiltrados = menuVisible(rol, permisosRepository::tieneCapability)

            val noLeidas = try {
                val resp = notificacionesApi.getNotificacionesActivas()
                resp.body()?.data?.size ?: 0
            } catch (_: Exception) { 0 }

            val noLeidasForo = try {
                val resp = mensajeriaApi.listarConversaciones(horarioId = null)
                resp.body()?.data
                    ?.filter { it.asunto.startsWith(FORO_PREFIX) }
                    ?.sumOf { it.mensajesNoLeidos } ?: 0
            } catch (_: Exception) { 0 }

            _menuItems.value = itemsFiltrados.map { item ->
                when {
                    item.ruta == "asistencia" && esDirector -> item.copy(ruta = "asistencia_director")
                    item.ruta == "notificaciones" -> item.copy(noLeidas = noLeidas)
                    item.ruta == "foro" -> item.copy(noLeidas = noLeidasForo)
                    else -> item
                }
            }
            if (viewAsSessionHolder.activa.value == null) {
                accesosRapidos.publicar(elegirAccesosRapidos(_menuItems.value))
            }
            menuDelUsuario.refrescar()
        }
    }

    private fun cargarDashboard() {
        _dashboard.value = DashboardState(cargando = true)
        viewModelScope.launch {
            try {
                val fecha = DateFormatters.hoy()
                val estDeferred = async { asistenciaApi.getEstadisticasDia(fecha) }
                val profDeferred = async { asistenciaApi.getAsistenciaDiaProfesores(fecha) }

                val estResp = estDeferred.await()
                val profResp = profDeferred.await()

                _dashboard.value = DashboardState(
                    cargando = false,
                    statsEstudiantes = if (estResp.isSuccessful) estResp.body()?.data else null,
                    statsProfesores = if (profResp.isSuccessful) profResp.body()?.data?.estadisticas else null
                )
            } catch (e: Exception) {
                Log.w("HomeVM", "Error cargando dashboard", e)
                _dashboard.value = DashboardState(cargando = false)
            }
        }
    }

    private fun cargarProfesorDashboard() {
        _profesorDashboard.value = ProfesorDashboardState(cargando = true)
        viewModelScope.launch {
            try {
                val resp = profesorApi.getEstadisticas()
                _profesorDashboard.value = ProfesorDashboardState(
                    cargando = false,
                    estadisticas = if (resp.isSuccessful) resp.body()?.data else null
                )
            } catch (e: Exception) {
                Log.w("HomeVM", "Error cargando estadísticas profesor", e)
                _profesorDashboard.value = ProfesorDashboardState(cargando = false)
            }
        }
    }

    private fun cargarMiAsistencia() {
        _miAsistencia.value = MiAsistenciaState(cargando = true)
        viewModelScope.launch {
            val now = DateFormatters.hoyLocal()
            val rol = sesion.getRol() ?: ""
            if (rol == Rol.ESTUDIANTE) {
                val entityId = sesion.getEntityId()
                asistenciaRepo.getMisAsistenciasEstudiante(entityId, now.month.number, now.year)
                    .onSuccess { data ->
                        _miAsistencia.value = MiAsistenciaState(resumen = data)
                    }
                    .onFailure {
                        Log.w("HomeVM", "Error cargando mi asistencia", it)
                        _miAsistencia.value = MiAsistenciaState()
                    }
            } else if (rol == Rol.APODERADO) {
                asistenciaRepo.getHijosApoderado()
                    .onSuccess { hijos ->
                        val primerHijo = hijos.firstOrNull()
                        if (primerHijo != null) {
                            asistenciaRepo.getAsistenciaHijo(primerHijo.estudianteId, now.month.number, now.year)
                                .onSuccess { data ->
                                    _miAsistencia.value = MiAsistenciaState(
                                        resumen = data,
                                        nombreHijo = primerHijo.nombreCompleto
                                    )
                                }
                                .onFailure {
                                    _miAsistencia.value = MiAsistenciaState(nombreHijo = primerHijo.nombreCompleto)
                                }
                        } else {
                            _miAsistencia.value = MiAsistenciaState()
                        }
                    }
                    .onFailure {
                        Log.w("HomeVM", "Error cargando hijos apoderado", it)
                        _miAsistencia.value = MiAsistenciaState()
                    }
            }
        }
    }

    private fun cargarEventos() {
        _eventos.value = EventosState(cargando = true)
        viewModelScope.launch {
            try {
                val anio = DateFormatters.hoyLocal().year
                val resp = eventosApi.getEventosActivos(anio)
                _eventos.value = EventosState(
                    cargando = false,
                    eventos = if (resp.isSuccessful) resp.body()?.data ?: emptyList() else emptyList()
                )
            } catch (e: Exception) {
                Log.w("HomeVM", "Error cargando eventos calendario", e)
                _eventos.value = EventosState(cargando = false)
            }
        }
    }

    private fun cargarHorarioHoy() {
        _horarioHoy.value = HorarioHoyState(cargando = true)
        viewModelScope.launch {
            try {
                val resp = horarioApi.getMiHorarioHoy()
                _horarioHoy.value = HorarioHoyState(
                    cargando = false,
                    clases = if (resp.isSuccessful) resp.body()?.data ?: emptyList() else emptyList()
                )
            } catch (e: Exception) {
                Log.w("HomeVM", "Error cargando horario hoy", e)
                _horarioHoy.value = HorarioHoyState(cargando = false)
            }
        }
    }

    fun recargarDashboard() { cargarDashboard() }

    fun recargar() {
        cargarMenu()
        cargarWidgetsDelRol()
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            permisosRepository.limpiar()
            rolRepository.limpiar()
            viewAsSessionHolder.salir()
            authRepository.logout()
            onDone()
        }
    }
}
