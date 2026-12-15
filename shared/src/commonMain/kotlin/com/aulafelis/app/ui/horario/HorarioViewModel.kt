package com.aulafelis.app.ui.horario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.archivos.VisorArchivos
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.CursosApi
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.SalonesApi
import com.aulafelis.app.data.network.api.VideoconferenciaApi
import com.aulafelis.app.data.network.dto.cursos.CursoListaDto
import com.aulafelis.app.data.network.dto.horario.*
import com.aulafelis.app.data.network.dto.salones.SalonListDto
import com.aulafelis.app.domain.model.Rol
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.aulafelis.app.data.network.extensions.errorMessage
import androidx.compose.runtime.Stable

// Modelo de UI — unifica HorarioItemDto y EstudianteHorarioItemDto
data class HorarioItem(
    val id: Int,
    val cursoId: Int?,
    val cursoNombre: String,
    val profesorNombre: String?,
    val diaSemana: Int,   // ya corregido: Sunday=0, Monday=1 ... Saturday=6
    val horaInicio: String,
    val horaFin: String,
    val aula: String?,
    val grado: String?,
    val seccion: String?,
    val salonId: Int?,
    val salonDescripcion: String = "",
    val estado: Boolean = true,
    val cantidadEstudiantes: Int = 0,
    val rowVersion: String?,
    val validationStatus: String? = null
)

data class HorarioEstadisticas(
    val totalHorarios: Int,
    val horariosActivos: Int,
    val horariosSinProfesor: Int,
    val horariosSinEstudiantes: Int,
    val horariosConConflicto: Int
)

@Stable
data class HorarioUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    // key = diaSemana corregido (1=Lunes..6=Sábado), value = lista ordenada por horaInicio
    val horarioPorDia: Map<Int, List<HorarioItem>> = emptyMap(),
    val diaSeleccionado: Int = diaSemanaHoy(),
    // Datos para el formulario (solo admin)
    val salones: List<SalonListDto> = emptyList(),
    val cursos: List<CursoListaDto> = emptyList(),
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val mensajeExito: String? = null
) {
    /** Solo tiene sentido para Director/Admin, que ven todos los horarios (no filtrados por
     * profesor/estudiante) — mismos 5 KPIs que `SchedulesDataFacade.calculateEstadisticas` en el web. */
    val estadisticasAdmin: HorarioEstadisticas?
        get() {
            if (horarioPorDia.isEmpty()) return null
            val todos = horarioPorDia.values.flatten()
            return HorarioEstadisticas(
                totalHorarios = todos.size,
                horariosActivos = todos.count { it.estado },
                horariosSinProfesor = todos.count { it.profesorNombre == null },
                horariosSinEstudiantes = todos.count { it.cantidadEstudiantes == 0 },
                horariosConConflicto = todos.count { it.validationStatus == "conflict" || it.validationStatus == "conflict_incomplete" }
            )
        }
}

// DB Sunday=7 → 0; resto igual
private fun fixDayOfWeek(db: Int): Int = if (db == 7) 0 else db

private fun diaSemanaHoy(): Int {
    val hoy = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    // isoDayNumber: Monday=1 ... Sunday=7 → convertir a Sunday=0
    return hoy.dayOfWeek.isoDayNumber % 7
}

class HorarioViewModel(
    private val horarioApi: HorarioApi,
    private val salonesApi: SalonesApi,
    private val cursosApi: CursosApi,
    private val videoApi: VideoconferenciaApi,
    private val sesion: Sesion,
    private val visorArchivos: VisorArchivos
) : ViewModel() {

    private val _uiState = MutableStateFlow(HorarioUiState(isLoading = true))
    val uiState: StateFlow<HorarioUiState> = _uiState.asStateFlow()

    val puedeEditar: Boolean get() = sesion.getRol() in Rol.ADMINISTRATIVOS

    val puedeVerContenido: Boolean get() = sesion.getRol() in setOf(Rol.PROFESOR, Rol.ESTUDIANTE)
    val esEstudiante: Boolean get() = sesion.getRol() == Rol.ESTUDIANTE

    init {
        cargar()
        if (puedeEditar) cargarFormData()
    }

    private fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val items: List<HorarioItem> = when (sesion.getRol()) {
                    Rol.ESTUDIANTE -> cargarEstudiante()
                    else -> cargarGeneral()
                }
                val porDia = items
                    .groupBy { it.diaSemana }
                    .mapValues { (_, list) -> list.sortedBy { it.horaInicio } }
                val diaHoy = diaSemanaHoy()
                val diaInicial = if (porDia.containsKey(diaHoy)) diaHoy
                                 else porDia.keys.minOrNull() ?: diaHoy
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    horarioPorDia = porDia,
                    diaSeleccionado = diaInicial
                )
            } catch (e: Exception) {
                Log.w("HorarioVM", "Error cargando horario", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Error de conexión"
                )
            }
        }
    }

    private fun cargarFormData() {
        viewModelScope.launch {
            try {
                val salonesResp = salonesApi.listar()
                if (salonesResp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(salones = salonesResp.body()?.data ?: emptyList())
                }
            } catch (e: Exception) { Log.w("HorarioVM", "Error cargando salones", e) }
        }
        viewModelScope.launch {
            try {
                val cursosResp = cursosApi.listar(estado = true, pageSize = 200)
                if (cursosResp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(cursos = cursosResp.body()?.data ?: emptyList())
                }
            } catch (e: Exception) { Log.w("HorarioVM", "Error cargando cursos", e) }
        }
    }

    private suspend fun cargarEstudiante(): List<HorarioItem> {
        val resp = horarioApi.getMisHorarios()
        if (!resp.isSuccessful) throw Exception(resp.errorMessage())
        return (resp.body()?.data ?: emptyList()).map {
            HorarioItem(
                id = it.id,
                cursoId = it.cursoId,
                cursoNombre = it.cursoNombre,
                profesorNombre = it.profesorNombreCompleto,
                diaSemana = fixDayOfWeek(it.diaSemana),
                horaInicio = it.horaInicio,
                horaFin = it.horaFin,
                aula = null,
                grado = null,
                seccion = null,
                salonId = it.salonId,
                salonDescripcion = it.salonDescripcion,
                cantidadEstudiantes = it.cantidadEstudiantes,
                rowVersion = null,
                validationStatus = null
            )
        }
    }

    private suspend fun cargarGeneral(): List<HorarioItem> {
        val resp = horarioApi.getHorarios()
        if (!resp.isSuccessful) throw Exception(resp.errorMessage())
        return (resp.body()?.data ?: emptyList()).map { it.toHorarioItem() }
    }

    fun seleccionarDia(dia: Int) {
        _uiState.value = _uiState.value.copy(diaSeleccionado = dia)
    }

    fun recargar() { cargar() }

    fun crear(diaSemana: Int, horaInicio: String, horaFin: String, salonId: Int, cursoId: Int, onExito: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = horarioApi.crear(HorarioCreateRequest(diaSemana, horaInicio, horaFin, salonId, cursoId))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Horario creado exitosamente")
                    cargar()
                    onExito()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("HorarioVM", "Error creando horario", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun actualizar(item: HorarioItem, diaSemana: Int, horaInicio: String, horaFin: String, salonId: Int, cursoId: Int, onExito: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                // Si no tenemos rowVersion en el item, lo buscamos por ID
                val rowVersion = item.rowVersion ?: run {
                    val detalle = horarioApi.getHorario(item.id)
                    detalle.body()?.data?.rowVersion ?: ""
                }
                val resp = horarioApi.actualizar(
                    item.id,
                    HorarioUpdateRequest(item.id, diaSemana, horaInicio, horaFin, salonId, cursoId, rowVersion)
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Horario actualizado exitosamente")
                    cargar()
                    onExito()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("HorarioVM", "Error actualizando horario", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun eliminar(id: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = horarioApi.eliminar(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        mensajeExito = "Horario eliminado exitosamente",
                        horarioPorDia = _uiState.value.horarioPorDia.mapValues { (_, items) ->
                            items.filter { it.id != id }
                        }.filter { it.value.isNotEmpty() }
                    )
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("HorarioVM", "Error eliminando horario", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun toggleEstado(id: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = horarioApi.toggleEstado(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Estado actualizado")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("HorarioVM", "Error toggling estado", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun limpiarErrorGuardado() {
        _uiState.value = _uiState.value.copy(errorGuardado = null)
    }

    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }

    // ─── Asignaciones ───────────────────────────────────────────────────────────

    fun asignarProfesor(horarioId: Int, profesorId: Int, onExito: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = horarioApi.asignarProfesor(AsignarProfesorRequest(horarioId, profesorId))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Profesor asignado exitosamente")
                    cargar()
                    onExito()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("HorarioVM", "Error asignando profesor", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun desasignarProfesor(horarioId: Int, onExito: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = horarioApi.desasignarProfesor(horarioId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Profesor desasignado")
                    cargar()
                    onExito()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("HorarioVM", "Error desasignando profesor", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun asignarEstudiantes(horarioId: Int, estudianteIds: List<Int>?, onExito: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = horarioApi.asignarEstudiantes(AsignarEstudiantesRequest(horarioId, estudianteIds))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Estudiantes asignados exitosamente")
                    cargar()
                    onExito()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("HorarioVM", "Error asignando estudiantes", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun asignarTodosEstudiantes(horarioId: Int, onExito: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = horarioApi.asignarTodosEstudiantes(horarioId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Todos los estudiantes asignados")
                    cargar()
                    onExito()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("HorarioVM", "Error asignando todos estudiantes", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun desasignarEstudiante(horarioId: Int, estudianteId: Int, onExito: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = horarioApi.desasignarEstudiante(horarioId, estudianteId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Estudiante desasignado")
                    cargar()
                    onExito()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("HorarioVM", "Error desasignando estudiante", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun unirseVideoconferencia(item: HorarioItem) {
        val roomName = if (item.salonId != null) "salon-${item.salonId}" else "horario-${item.id}"
        viewModelScope.launch {
            try {
                val resp = videoApi.getToken(roomName)
                if (resp.isSuccessful) {
                    val data = resp.body() ?: return@launch
                    val url = "https://8x8.vc/${data.appId}/${roomName}?jwt=${data.jwt}"
                    visorArchivos.abrirUrl(url)
                } else {
                    _uiState.value = _uiState.value.copy(errorGuardado = "Error al obtener token de videoconferencia")
                }
            } catch (e: Exception) {
                Log.w("HorarioVM", "Error uniéndose a videoconferencia", e)
                _uiState.value = _uiState.value.copy(errorGuardado = e.message)
            }
        }
    }
}

private fun HorarioItemDto.toHorarioItem() = HorarioItem(
    id = id,
    cursoId = cursoId,
    cursoNombre = cursoNombre,
    profesorNombre = profesorNombre,
    diaSemana = if (diaSemana == 7) 0 else diaSemana,
    horaInicio = horaInicio,
    horaFin = horaFin,
    aula = aula,
    grado = grado,
    seccion = seccion,
    salonId = salonId,
    salonDescripcion = salonDescripcion,
    estado = estado,
    cantidadEstudiantes = cantidadEstudiantes,
    rowVersion = rowVersion,
    validationStatus = validationStatus
)
