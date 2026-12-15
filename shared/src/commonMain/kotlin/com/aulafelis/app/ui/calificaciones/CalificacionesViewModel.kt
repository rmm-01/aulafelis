package com.aulafelis.app.ui.calificaciones

import kotlin.math.roundToInt
import kotlin.math.roundToLong
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.archivos.MimeTypes
import com.aulafelis.app.core.archivos.VisorArchivos
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.SesionEfectiva
import com.aulafelis.app.data.network.api.AsistenciaApi
import com.aulafelis.app.data.network.api.CalificacionesApi
import com.aulafelis.app.data.network.api.HorarioApi
import com.aulafelis.app.data.network.dto.asistencia.HijoApoderadoDto
import com.aulafelis.app.data.network.dto.calificaciones.*
import com.aulafelis.app.data.repository.CalificacionOfflineRepository
import com.aulafelis.app.domain.model.Rol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.compose.runtime.Stable
import com.aulafelis.app.data.network.extensions.errorMessage

data class CursoProfesorItem(
    val salonId: Int,
    val cursoId: Int,
    val cursoNombre: String,
    val grado: String,
    val seccion: String
)

@Stable
data class CalificacionesUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    // Estudiante
    val misNotas: List<EstudianteMisNotasDto> = emptyList(),
    // Profesor — lista de cursos que dicta
    val cursosProfesor: List<CursoProfesorItem> = emptyList(),
    val cursoSeleccionado: CursoProfesorItem? = null,
    // Notas del salón seleccionado
    val salonNotas: SalonNotasResumenDto? = null,
    // Guardado de notas
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val mensajeRol: String? = null,
    // Apoderado
    val hijos: List<HijoApoderadoDto> = emptyList(),
    val hijoSeleccionado: HijoApoderadoDto? = null,
    // CRUD evaluaciones/periodos
    val operandoId: Int? = null,
    val mensajeExito: String? = null,
    // Simulador de notas (Estudiante) — cálculo 100% local, no llama al backend
    val simuladorCurso: EstudianteMisNotasDto? = null,
    // Profesor: confirmación de cambio de modalidad (grupal/individual) con su impacto
    val cambioModalidad: CambioModalidadState? = null,
    val notasSimuladas: Map<Int, Double?> = emptyMap()
) {
    val promedioSimulado: Double?
        get() {
            val curso = simuladorCurso ?: return null
            val items = curso.evaluaciones.mapNotNull { eval ->
                val nota = notasSimuladas[eval.id] ?: return@mapNotNull null
                nota to eval.peso
            }
            return calcularPromedioPonderado(items)
        }

    val porcentajeEvaluado: Int
        get() {
            val curso = simuladorCurso ?: return 0
            val pesoConNota = curso.evaluaciones
                .filter { notasSimuladas[it.id] != null }
                .sumOf { it.peso }
            return (pesoConNota * 100).roundToInt()
        }
}

/** Réplica de calcularPromedioPonderado del frontend web (calificacion.utils.ts). */
private fun calcularPromedioPonderado(notas: List<Pair<Double, Double>>): Double? {
    if (notas.isEmpty()) return null
    val suma = notas.sumOf { (nota, peso) -> nota * peso }
    return (suma * 10).roundToLong() / 10.0
}

class CalificacionesViewModel(
    private val api: CalificacionesApi,
    private val horarioApi: HorarioApi,
    private val asistenciaApi: AsistenciaApi,
    private val sesionEfectiva: SesionEfectiva,
    private val calificacionRepo: CalificacionOfflineRepository,
    private val visorArchivos: VisorArchivos
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalificacionesUiState(isLoading = true))
    val uiState: StateFlow<CalificacionesUiState> = _uiState.asStateFlow()

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                when (sesionEfectiva.rol()) {
                    Rol.ESTUDIANTE -> cargarEstudiante()
                    Rol.PROFESOR   -> cargarCursosProfesor()
                    Rol.APODERADO  -> cargarHijosApoderado()
                    else -> _uiState.value = CalificacionesUiState(
                        mensajeRol = "Módulo de calificaciones no disponible para tu rol en esta vista."
                    )
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error cargando calificaciones", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Error de conexión"
                )
            }
        }
    }

    private suspend fun cargarEstudiante() {
        calificacionRepo.getMisNotas()
            .onSuccess { cursos ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    misNotas = cursos
                )
            }
            .onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Error de conexión"
                )
            }
    }

    private suspend fun cargarCursosProfesor() {
        val response = horarioApi.getHorarios()
        if (response.isSuccessful) {
            val horarios = response.body()?.data ?: emptyList()
            // Deduplicar por (salonId, cursoId)
            val cursos = horarios
                .filter { it.salonId != null && it.cursoId != null }
                .distinctBy { Pair(it.salonId, it.cursoId) }
                .map { h ->
                    CursoProfesorItem(
                        salonId = h.salonId!!,
                        cursoId = h.cursoId!!,
                        cursoNombre = h.cursoNombre,
                        grado = h.grado ?: "",
                        seccion = h.seccion ?: ""
                    )
                }
            _uiState.value = _uiState.value.copy(isLoading = false, cursosProfesor = cursos)
        } else {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = response.errorMessage()
            )
        }
    }

    fun seleccionarCurso(curso: CursoProfesorItem) {
        _uiState.value = _uiState.value.copy(cursoSeleccionado = curso, salonNotas = null)
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = api.getNotasSalon(curso.salonId, curso.cursoId)
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        salonNotas = response.body()?.data
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = response.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error cargando notas del salón seleccionado", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Error de conexión"
                )
            }
        }
    }

    fun volverALista() {
        _uiState.value = _uiState.value.copy(cursoSeleccionado = null, salonNotas = null, error = null)
    }

    // ─── Apoderado ──────────────────────────────────────────────────────────────

    private suspend fun cargarHijosApoderado() {
        val response = asistenciaApi.getHijosApoderado()
        if (response.isSuccessful) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                hijos = response.body()?.data ?: emptyList()
            )
        } else {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = response.errorMessage()
            )
        }
    }

    fun seleccionarHijo(hijo: HijoApoderadoDto) {
        _uiState.value = _uiState.value.copy(
            hijoSeleccionado = hijo,
            misNotas = emptyList(),
            mensajeRol = "Las notas de ${hijo.nombreCompleto} estarán disponibles próximamente.",
            error = null
        )
    }

    fun volverAHijos() {
        _uiState.value = _uiState.value.copy(
            hijoSeleccionado = null,
            misNotas = emptyList(),
            mensajeRol = null,
            error = null
        )
    }

    fun guardarNotas(calificacionId: Int, notas: List<NotaEntradaDto>) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val response = api.calificarLote(calificacionId, CalificarLoteDto(notas))
                if (response.isSuccessful) {
                    // Recargar notas del salón para reflejar cambios
                    val curso = _uiState.value.cursoSeleccionado ?: return@launch
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Notas guardadas")
                    val detalle = api.getNotasSalon(curso.salonId, curso.cursoId)
                    if (detalle.isSuccessful) {
                        _uiState.value = _uiState.value.copy(salonNotas = detalle.body()?.data)
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        errorGuardado = response.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error guardando notas en lote", e)
                _uiState.value = _uiState.value.copy(
                    guardando = false,
                    errorGuardado = e.message ?: "Error de conexión"
                )
            }
        }
    }

    fun actualizarNota(notaId: Int, nota: Double, observacion: String?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val response = api.actualizarNota(notaId, ActualizarNotaDto(nota, observacion))
                if (response.isSuccessful) {
                    val curso = _uiState.value.cursoSeleccionado ?: return@launch
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Nota actualizada")
                    val detalle = api.getNotasSalon(curso.salonId, curso.cursoId)
                    if (detalle.isSuccessful) {
                        _uiState.value = _uiState.value.copy(salonNotas = detalle.body()?.data)
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        guardando = false,
                        errorGuardado = response.errorMessage()
                    )
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error actualizando nota", e)
                _uiState.value = _uiState.value.copy(
                    guardando = false,
                    errorGuardado = e.message ?: "Error de conexión"
                )
            }
        }
    }

    fun descargarBoletin(estudianteId: Int, salonId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.descargarBoletin(estudianteId, salonId)
                if (resp.isSuccessful) {
                    val bytes = resp.body() ?: return@launch
                    visorArchivos.abrirDescarga(bytes, "boletin_${estudianteId}.pdf", MimeTypes.PDF)
                    _uiState.value = _uiState.value.copy(guardando = false)
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error descargando boletín PDF", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun descargarBoletinSalon(salonId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.descargarBoletinSalon(salonId)
                if (resp.isSuccessful) {
                    val bytes = resp.body() ?: return@launch
                    visorArchivos.abrirDescarga(bytes, "boletines_salon_${salonId}.pdf", MimeTypes.PDF)
                    _uiState.value = _uiState.value.copy(guardando = false)
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error descargando boletines del salón (PDF)", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun descargarBoletinExcel(estudianteId: Int, salonId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.descargarBoletinExcel(estudianteId, salonId)
                if (resp.isSuccessful) {
                    val bytes = resp.body() ?: return@launch
                    visorArchivos.abrirDescarga(bytes, "boletin_${estudianteId}.xlsx", MimeTypes.EXCEL)
                    _uiState.value = _uiState.value.copy(guardando = false)
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error descargando boletín Excel", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun descargarBoletinSalonExcel(salonId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.descargarBoletinSalonExcel(salonId)
                if (resp.isSuccessful) {
                    val bytes = resp.body() ?: return@launch
                    visorArchivos.abrirDescarga(bytes, "boletines_salon_${salonId}.xlsx", MimeTypes.EXCEL)
                    _uiState.value = _uiState.value.copy(guardando = false)
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error descargando boletines del salón (Excel)", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    // ─── CRUD evaluaciones ─────────────────────────────────────────────────────

    fun crearCalificacion(request: CrearCalificacionDto) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.crearCalificacion(request)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Evaluación creada")
                    recargarSalonNotas()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error creando evaluación", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun eliminarCalificacion(id: Int) {
        if (_uiState.value.operandoId == id) return
        _uiState.value = _uiState.value.copy(operandoId = id)
        viewModelScope.launch {
            try {
                val resp = api.eliminarCalificacion(id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(operandoId = null, mensajeExito = "Evaluación eliminada")
                    recargarSalonNotas()
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error eliminando evaluación", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    /** Pide al backend qué pasaría con las notas antes de cambiar la modalidad. */
    fun previsualizarCambioModalidad(evaluacion: CalificacionConNotasDto) {
        val destino = !evaluacion.esGrupal
        _uiState.value = _uiState.value.copy(cambioModalidad = CambioModalidadState(evaluacion.id, evaluacion.titulo, destino))
        viewModelScope.launch {
            try {
                val resp = api.getImpactoCambioTipo(evaluacion.id, destino)
                val actual = _uiState.value.cambioModalidad ?: return@launch
                _uiState.value = _uiState.value.copy(
                    cambioModalidad = if (resp.isSuccessful) actual.copy(impacto = resp.body()?.data, cargando = false)
                    else actual.copy(cargando = false, error = resp.errorMessage())
                )
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error consultando impacto de cambio de tipo", e)
                _uiState.value.cambioModalidad?.let {
                    _uiState.value = _uiState.value.copy(cambioModalidad = it.copy(cargando = false, error = e.message))
                }
            }
        }
    }

    fun confirmarCambioModalidad() {
        val cambio = _uiState.value.cambioModalidad ?: return
        _uiState.value = _uiState.value.copy(cambioModalidad = null)
        cambiarTipo(cambio.evaluacionId, cambio.esGrupalDestino)
    }

    fun cancelarCambioModalidad() {
        _uiState.value = _uiState.value.copy(cambioModalidad = null)
    }

    fun cambiarTipo(id: Int, esGrupal: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.cambiarTipo(id, CambiarTipoCalificacionDto(esGrupal))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Tipo cambiado")
                    recargarSalonNotas()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error cambiando tipo", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun eliminarNotaEstudiante(calificacionId: Int, estudianteId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.eliminarNotaEstudiante(calificacionId, estudianteId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Nota eliminada")
                    recargarSalonNotas()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error eliminando nota", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    // ─── CRUD períodos ──────────────────────────────────────────────────────────

    fun crearPeriodo(request: CrearPeriodoDto) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = api.crearPeriodo(request)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, mensajeExito = "Período creado")
                    recargarSalonNotas()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error creando período", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun eliminarPeriodo(periodoId: Int) {
        if (_uiState.value.operandoId == periodoId) return
        _uiState.value = _uiState.value.copy(operandoId = periodoId)
        viewModelScope.launch {
            try {
                val resp = api.eliminarPeriodo(periodoId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(operandoId = null, mensajeExito = "Período eliminado")
                    recargarSalonNotas()
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CalificacionesVM", "Error eliminando período", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }

    // ─── Simulador de notas (Estudiante) ───────────────────────────────────────

    fun abrirSimulador(curso: EstudianteMisNotasDto) {
        _uiState.value = _uiState.value.copy(
            simuladorCurso = curso,
            notasSimuladas = curso.evaluaciones.associate { it.id to it.nota }
        )
    }

    fun cerrarSimulador() {
        _uiState.value = _uiState.value.copy(simuladorCurso = null, notasSimuladas = emptyMap())
    }

    fun actualizarNotaSimulada(calificacionId: Int, nota: Double?) {
        _uiState.value = _uiState.value.copy(
            notasSimuladas = _uiState.value.notasSimuladas + (calificacionId to nota)
        )
    }

    fun resetearSimulacion() {
        val curso = _uiState.value.simuladorCurso ?: return
        _uiState.value = _uiState.value.copy(
            notasSimuladas = curso.evaluaciones.associate { it.id to it.nota }
        )
    }

    private suspend fun recargarSalonNotas() {
        val curso = _uiState.value.cursoSeleccionado ?: return
        try {
            val detalle = api.getNotasSalon(curso.salonId, curso.cursoId)
            if (detalle.isSuccessful) {
                _uiState.value = _uiState.value.copy(salonNotas = detalle.body()?.data)
            }
        } catch (e: Exception) {
            Log.w("CalificacionesVM", "Error recargando notas del salón", e)
        }
    }
}

data class CambioModalidadState(
    val evaluacionId: Int,
    val titulo: String,
    val esGrupalDestino: Boolean,
    val impacto: ImpactoCambioTipoDto? = null,
    val cargando: Boolean = true,
    val error: String? = null
)

/** Resumen legible del impacto; vacío si el cambio no toca ninguna nota. */
fun resumenImpacto(i: ImpactoCambioTipoDto): List<String> = buildList {
    if (i.notasConservadas > 0) add("${i.notasConservadas} notas se conservan")
    if (i.notasQuePasanAExcepcion > 0) add("${i.notasQuePasanAExcepcion} notas pasan a excepción individual")
    if (i.notasSinGrupo > 0) add("${i.notasSinGrupo} estudiantes quedan sin grupo")
    if (i.gruposQueDejanDeExistir > 0) add("${i.gruposQueDejanDeExistir} grupos dejan de existir")
    if (i.entregasPublicadasQueCambianDeVisibilidad > 0) {
        add("${i.entregasPublicadasQueCambianDeVisibilidad} entregas publicadas cambian de visibilidad entre compañeros")
    }
}
