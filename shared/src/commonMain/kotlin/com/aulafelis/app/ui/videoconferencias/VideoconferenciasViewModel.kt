package com.aulafelis.app.ui.videoconferencias

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.archivos.VisorArchivos
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.api.VideoconferenciaApi
import com.aulafelis.app.data.network.dto.horario.EstudianteHorarioItemDto
import com.aulafelis.app.data.network.dto.horario.HorarioItemDto
import com.aulafelis.app.data.network.dto.videoconferencia.VideoTokenDto
import com.aulafelis.app.data.network.extensions.errorMessage
import com.aulafelis.app.domain.model.Rol
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

@Stable
data class VideoconferenciaItem(
    val horarioId: Int,
    val cursoNombre: String,
    val salonDescripcion: String,
    val profesorNombre: String?,
    val cantidadEstudiantes: Int?,
    // ya normalizado: Sunday=0 .. Saturday=6 (igual criterio que HorarioViewModel.fixDayOfWeek)
    val diaSemana: Int,
    val horaInicio: String,
    val horaFin: String,
    val habilitada: Boolean,
    // Lo calcula el backend: sala abierta a estudiantes fuera de horario ahora mismo.
    val aperturaFueraDeHorario: Boolean = false
)

enum class EstadoSala { DISPONIBLE, FUERA_DE_HORARIO, ESPERANDO_APERTURA, NO_HABILITADA }

/** Cada cuánto avisa el moderador que sigue en la sala. Muy por debajo del TTL de 2 min del backend
 * (`AperturaFueraDeHorario.PresenciaTtl`), para tolerar que se pierda un latido. */
const val PRESENCIA_INTERVALO_MS = 45_000L

/** Opciones del diálogo de apertura; null = solo mientras el profesor esté en la sala. */
val DURACIONES_APERTURA: List<Duration?> = listOf(null, 1.hours, 2.hours, 4.hours)

/** El backend interpreta `desde`/`hasta` como hora de pared de Perú, sin importar la zona del equipo. */
private val ZONA_PERU = TimeZone.of("America/Lima")

/** Espejo client-side de `Videoconferencia:ModeratorGraceMinutes` (default 15 en appsettings.json
 * del backend) — solo pinta el estado antes del click; la validación real es server-side. */
const val MODERATOR_GRACE_MINUTES = 15

@Stable
data class VideoconferenciasUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val items: List<VideoconferenciaItem> = emptyList(),
    val resolviendoHabilitacionId: Int? = null,
    val errorAccion: String? = null,
    val excepcionItem: VideoconferenciaItem? = null,
    val excepcionGuardando: Boolean = false,
    // Diálogo de apertura: habilitar la sala fuera del horario de clase pide motivo.
    val aperturaItem: VideoconferenciaItem? = null,
    val aperturaGuardando: Boolean = false,
    // Horario cuya presencia se está reportando (el moderador entró a la sala desde la app).
    val presenciaHorarioId: Int? = null
)

private fun fixDayOfWeek(db: Int): Int = if (db == 7) 0 else db

class VideoconferenciasViewModel(
    private val horarioApi: HorarioApi,
    private val videoconferenciaApi: VideoconferenciaApi,
    private val sesion: Sesion,
    private val visorArchivos: VisorArchivos
) : ViewModel() {

    private val _uiState = MutableStateFlow(VideoconferenciasUiState(isLoading = true))
    val uiState: StateFlow<VideoconferenciasUiState> = _uiState.asStateFlow()

    val esModerador: Boolean
        get() = sesion.getRol() == Rol.PROFESOR || sesion.getRol() in Rol.ADMINISTRATIVOS

    private var presenciaJob: Job? = null

    init { cargar() }

    /** [silencioso] = refresco periódico: sin shimmer, para no parpadear la lista. */
    fun cargar(silencioso: Boolean = false) {
        viewModelScope.launch {
            if (!silencioso) _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                when (sesion.getRol()) {
                    Rol.ESTUDIANTE -> {
                        val resp = horarioApi.getMisHorarios()
                        if (resp.isSuccessful) {
                            val items = resp.body()?.data?.map { it.aItem() } ?: emptyList()
                            _uiState.value = _uiState.value.copy(isLoading = false, items = items)
                        } else {
                            _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                        }
                    }
                    Rol.PROFESOR -> {
                        val entityId = sesion.getEntityId()
                        val resp = horarioApi.getHorarios(profesorId = entityId)
                        if (resp.isSuccessful) {
                            val items = resp.body()?.data
                                ?.filter { it.profesorId == entityId }
                                ?.map { it.aItem() } ?: emptyList()
                            _uiState.value = _uiState.value.copy(isLoading = false, items = items)
                        } else {
                            _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                        }
                    }
                    else -> {
                        val resp = horarioApi.getHorarios()
                        if (resp.isSuccessful) {
                            val items = resp.body()?.data?.map { it.aItem() } ?: emptyList()
                            _uiState.value = _uiState.value.copy(isLoading = false, items = items)
                        } else {
                            _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("VideoconferenciasVM", "Error cargando cursos", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    /** Réplica de `resolveEstadoSala`/`estaDentroDeVentana` (web): el rol moderador tiene ventana
     * ampliada y no depende de su propio toggle para entrar. Solo un hint de UI — la autoridad es
     * el gate server-side. */
    fun estadoDe(item: VideoconferenciaItem, ahora: kotlinx.datetime.LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())): EstadoSala {
        val graceMinutes = if (esModerador) MODERATOR_GRACE_MINUTES else 0
        val diaActual = ahora.dayOfWeek.isoDayNumber % 7
        val inicio = toMinutos(item.horaInicio) - graceMinutes
        val fin = toMinutos(item.horaFin) + graceMinutes
        val actual = ahora.hour * 60 + ahora.minute
        val dentroDeVentana = diaActual == item.diaSemana && actual in inicio..fin

        if (esModerador) return if (dentroDeVentana) EstadoSala.DISPONIBLE else EstadoSala.FUERA_DE_HORARIO
        if (dentroDeVentana) return if (item.habilitada) EstadoSala.DISPONIBLE else EstadoSala.NO_HABILITADA
        // Estudiante fuera de horario: además de habilitada, el backend debe reportar la apertura.
        if (!item.habilitada) return EstadoSala.FUERA_DE_HORARIO
        return if (item.aperturaFueraDeHorario) EstadoSala.DISPONIBLE else EstadoSala.ESPERANDO_APERTURA
    }

    /** Fuera del horario de clase exacto (sin gracia): abrir la sala a estudiantes exige motivo. */
    fun fueraDeHorarioDeClase(item: VideoconferenciaItem, ahora: LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())): Boolean {
        val diaActual = ahora.dayOfWeek.isoDayNumber % 7
        val actual = ahora.hour * 60 + ahora.minute
        return !(diaActual == item.diaSemana && actual in toMinutos(item.horaInicio)..toMinutos(item.horaFin))
    }

    fun roomNameDe(item: VideoconferenciaItem): String =
        "aulafeliswebsala${item.horarioId}${sanitizarNombreCurso(item.cursoNombre)}"

    fun unirse(item: VideoconferenciaItem) {
        viewModelScope.launch {
            try {
                val resp = videoconferenciaApi.getToken(roomNameDe(item))
                if (resp.isSuccessful) {
                    resp.body()?.let { abrirSala(item, it) }
                } else {
                    _uiState.value = _uiState.value.copy(errorAccion = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("VideoconferenciasVM", "Error uniéndose a la sala", e)
                _uiState.value = _uiState.value.copy(errorAccion = e.message)
            }
        }
    }

    private fun abrirSala(item: VideoconferenciaItem, token: VideoTokenDto) {
        visorArchivos.abrirUrl("https://8x8.vc/${token.appId}/${roomNameDe(item)}?jwt=${token.jwt}")
        if (esModerador) iniciarPresencia(item.horarioId)
    }

    /**
     * Latido de presencia mientras el moderador está en la sala: es lo que deja entrar a los
     * estudiantes fuera de horario cuando no hay intervalo fijado.
     *
     * shortcut: la sala se abre en el navegador o la app de Jitsi, fuera de esta app, así que no
     * hay evento de "salió de la sala". El latido corre mientras viva el ViewModel (pantalla en el
     * back stack) o hasta que el profesor toque "Salí de la sala". Si Android mata el proceso en
     * segundo plano, el latido se corta y la sala se cierra a los 2 min. Pasar a un foreground
     * service si los profesores reportan cortes.
     */
    private fun iniciarPresencia(horarioId: Int) {
        presenciaJob?.cancel()
        _uiState.value = _uiState.value.copy(presenciaHorarioId = horarioId)
        presenciaJob = viewModelScope.launch {
            while (isActive) {
                try {
                    videoconferenciaApi.registrarPresencia(horarioId)
                } catch (e: Exception) {
                    Log.w("VideoconferenciasVM", "Error enviando presencia", e)
                }
                delay(PRESENCIA_INTERVALO_MS)
            }
        }
    }

    fun detenerPresencia() {
        presenciaJob?.cancel()
        presenciaJob = null
        _uiState.value = _uiState.value.copy(presenciaHorarioId = null)
    }

    /** Habilitar fuera del horario de clase abre el diálogo de motivo; el resto va directo. */
    fun toggleHabilitacion(item: VideoconferenciaItem, ahora: LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())) {
        if (!item.habilitada && fueraDeHorarioDeClase(item, ahora)) {
            _uiState.value = _uiState.value.copy(aperturaItem = item)
            return
        }
        guardarHabilitacion(item, !item.habilitada)
    }

    fun cerrarApertura() {
        _uiState.value = _uiState.value.copy(aperturaItem = null, aperturaGuardando = false)
    }

    /** [duracion] null = abierta solo mientras el profesor esté en la sala (latido de presencia). */
    fun confirmarApertura(motivo: String, duracion: Duration?) {
        val item = _uiState.value.aperturaItem ?: return
        val intervalo = duracion?.let { intervaloDesdeAhora(it) }
        guardarHabilitacion(item, true, intervalo?.first, intervalo?.second, motivo.trim())
    }

    private fun guardarHabilitacion(
        item: VideoconferenciaItem,
        habilitada: Boolean,
        desde: String? = null,
        hasta: String? = null,
        motivo: String? = null,
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                resolviendoHabilitacionId = item.horarioId,
                aperturaGuardando = motivo != null,
                errorAccion = null
            )
            try {
                val resp = videoconferenciaApi.setHabilitacion(item.horarioId, habilitada, desde, hasta, motivo)
                if (resp.isSuccessful) {
                    val nuevoValor = resp.body()?.data ?: habilitada
                    _uiState.value = _uiState.value.copy(
                        resolviendoHabilitacionId = null,
                        aperturaItem = null,
                        aperturaGuardando = false,
                        items = _uiState.value.items.map {
                            if (it.horarioId == item.horarioId) it.copy(habilitada = nuevoValor) else it
                        }
                    )
                } else {
                    _uiState.value = _uiState.value.copy(resolviendoHabilitacionId = null, aperturaGuardando = false, errorAccion = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("VideoconferenciasVM", "Error cambiando habilitación", e)
                _uiState.value = _uiState.value.copy(resolviendoHabilitacionId = null, aperturaGuardando = false, errorAccion = e.message)
            }
        }
    }

    fun abrirExcepcion(item: VideoconferenciaItem) {
        _uiState.value = _uiState.value.copy(excepcionItem = item)
    }

    fun cerrarExcepcion() {
        _uiState.value = _uiState.value.copy(excepcionItem = null, excepcionGuardando = false)
    }

    fun confirmarExcepcion(motivo: String) {
        val item = _uiState.value.excepcionItem ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(excepcionGuardando = true, errorAccion = null)
            try {
                val resp = videoconferenciaApi.getTokenConExcepcion(roomNameDe(item), motivo)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(excepcionGuardando = false, excepcionItem = null)
                    resp.body()?.let { abrirSala(item, it) }
                } else {
                    _uiState.value = _uiState.value.copy(excepcionGuardando = false, errorAccion = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("VideoconferenciasVM", "Error solicitando excepción", e)
                _uiState.value = _uiState.value.copy(excepcionGuardando = false, errorAccion = e.message)
            }
        }
    }

    fun limpiarError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun limpiarErrorAccion() {
        _uiState.value = _uiState.value.copy(errorAccion = null)
    }

    private fun EstudianteHorarioItemDto.aItem() = VideoconferenciaItem(
        horarioId = id,
        cursoNombre = cursoNombre,
        salonDescripcion = salonDescripcion,
        profesorNombre = profesorNombreCompleto,
        cantidadEstudiantes = cantidadEstudiantes,
        diaSemana = fixDayOfWeek(diaSemana),
        horaInicio = horaInicio,
        horaFin = horaFin,
        habilitada = habilitada,
        aperturaFueraDeHorario = aperturaFueraDeHorario
    )

    private fun HorarioItemDto.aItem() = VideoconferenciaItem(
        horarioId = id,
        cursoNombre = cursoNombre,
        salonDescripcion = salonDescripcion,
        profesorNombre = profesorNombre,
        cantidadEstudiantes = cantidadEstudiantes,
        diaSemana = fixDayOfWeek(diaSemana),
        horaInicio = horaInicio,
        horaFin = horaFin,
        habilitada = habilitada,
        aperturaFueraDeHorario = aperturaFueraDeHorario
    )
}

/** `yyyy-MM-ddTHH:mm` en hora de Perú, de [ahora] a [ahora] + [duracion]. */
fun intervaloDesdeAhora(duracion: Duration, ahora: Instant = Clock.System.now()): Pair<String, String> {
    fun aPared(i: Instant): String {
        val t = i.toLocalDateTime(ZONA_PERU)
        return "${t.date}T${t.hour.toString().padStart(2, '0')}:${t.minute.toString().padStart(2, '0')}"
    }
    return aPared(ahora) to aPared(ahora + duracion)
}

private fun toMinutos(hhmm: String): Int {
    val partes = hhmm.split(":")
    return partes[0].toInt() * 60 + partes.getOrElse(1) { "0" }.toInt()
}

private val TILDES = mapOf(
    'á' to 'a', 'é' to 'e', 'í' to 'i', 'ó' to 'o', 'ú' to 'u', 'ñ' to 'n', 'ü' to 'u'
)

/** Réplica de `VideoconferenciasFacade.getRoomName` (web): sin tildes, minúsculas, solo [a-z0-9] —
 * debe coincidir con el nombre que arma el web para el mismo horario. */
private fun sanitizarNombreCurso(nombre: String): String =
    nombre.lowercase()
        .map { TILDES[it] ?: it }
        .filter { it in 'a'..'z' || it in '0'..'9' }
        .joinToString("")
