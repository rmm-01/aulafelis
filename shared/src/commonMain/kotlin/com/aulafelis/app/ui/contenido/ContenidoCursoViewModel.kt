package com.aulafelis.app.ui.contenido

import kotlinx.serialization.builtins.nullable
import com.aulafelis.app.data.repository.claveCache
import com.aulafelis.app.data.repository.CacheRespuestas
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.archivos.ArchivoMetadatos
import com.aulafelis.app.core.archivos.ArchivoRef
import com.aulafelis.app.core.archivos.LectorArchivos
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.SesionEfectiva
import com.aulafelis.app.data.network.api.BlobStorageApi
import com.aulafelis.app.data.network.api.ContenidoCursoApi
import com.aulafelis.app.data.network.api.EstudianteContenidoApi
import com.aulafelis.app.data.network.api.GrupoContenidoApi
import com.aulafelis.app.data.network.api.EstudianteCursoApi
import com.aulafelis.app.data.network.dto.contenido.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.aulafelis.app.data.network.api.CalificacionesApi
import com.aulafelis.app.data.network.dto.calificaciones.CrearCalificacionDto
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import androidx.compose.runtime.Stable
import com.aulafelis.app.data.network.extensions.errorMessage
import com.aulafelis.app.domain.model.Rol
import kotlinx.datetime.LocalDate
import com.aulafelis.app.core.util.DateFormatters

data class TareaDialogState(
    val semanaId: Int,
    val tarea: CursoContenidoTareaDto? = null  // null = crear
)

@Stable
data class ContenidoCursoUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val contenido: CursoContenidoDetalleDto? = null,
    val esProfesor: Boolean = false,
    val miEstudianteId: Int? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    // Diálogo editar semana
    val semanaEditando: CursoContenidoSemanaDto? = null,
    // Diálogo crear/editar tarea
    val tareaDialog: TareaDialogState? = null,
    // Entregas estudiantes (Profesor)
    val entregasDialog: List<SemanaEstudianteArchivosDto>? = null,
    val entregasTareaDialog: List<EstudianteTareaArchivosGroupDto>? = null,
    val cargandoEntregas: Boolean = false,
    // Grupos
    val gruposDialog: GruposResumenDto? = null,
    val cargandoGrupos: Boolean = false,
    val errorGrupos: String? = null,
    // Estudiante: su entrega por tarea (tareaId → archivos). null = aún no cargada; mientras
    // tanto no se muestra estado, para no pintar "Pendiente" en una tarea ya entregada.
    val misEntregas: Map<Int, List<EstudianteTareaArchivoDto>>? = null,
    // Profesor: formulario "Nueva evaluación" de una semana
    val evaluacionDialog: EvaluacionDialogState? = null,
    /** No nulo si [contenido] es lo guardado en el teléfono porque no hubo conexión. */
    val guardadoEnMs: Long? = null
)

/** [cupoRestante] en fracción de 1 (0.35 = 35 %); null mientras carga o si no se pudo leer. */
data class EvaluacionDialogState(
    val semana: CursoContenidoSemanaDto,
    val cupoRestante: Double? = null
)

/**
 * Validación del formulario de evaluación antes de enviarlo. El backend repite cada regla
 * (EVALUACION_PESO_INVALIDO / EVALUACION_PESO_EXCEDIDO); aquí solo se evita el viaje.
 */
fun errorEvaluacion(titulo: String, pesoPorcentaje: Int?, fecha: String, cupoRestante: Double?): String? = when {
    titulo.isBlank() -> "Indica un título"
    pesoPorcentaje == null || pesoPorcentaje !in 1..100 -> "El peso debe estar entre 1 y 100 %"
    cupoRestante != null && pesoPorcentaje > (cupoRestante * 100).roundToInt() ->
        "El peso supera lo que queda disponible del curso (${(cupoRestante * 100).roundToInt()} %)"
    runCatching { LocalDate.parse(fecha) }.isFailure -> "Fecha inválida (usa AAAA-MM-DD)"
    else -> null
}

enum class EstadoEntrega(val etiqueta: String) {
    ENTREGADA("Entregada"), PENDIENTE("Pendiente de entrega"), VENCIDA("Vencida sin entrega")
}

/**
 * Estado de una tarea para el estudiante, inferido de su entrega (el backend no tiene un campo de
 * estado): entregada con al menos un archivo publicado; si no, vencida o pendiente según la fecha
 * límite. Null mientras la entrega no esté cargada.
 */
fun estadoEntrega(fechaLimite: String?, misArchivos: List<EstudianteTareaArchivoDto>?, hoy: LocalDate): EstadoEntrega? = when {
    misArchivos == null -> null
    misArchivos.any { it.publicado } -> EstadoEntrega.ENTREGADA
    fechaLimite != null && fechaLimite.take(10) < hoy.toString() -> EstadoEntrega.VENCIDA
    else -> EstadoEntrega.PENDIENTE
}

class ContenidoCursoViewModel(
    private val contenidoApi: ContenidoCursoApi,
    private val estudianteApi: EstudianteContenidoApi,
    private val blobApi: BlobStorageApi,
    private val sesionEfectiva: SesionEfectiva,
    private val grupoApi: GrupoContenidoApi,
    private val estudianteCursoApi: EstudianteCursoApi,
    private val lectorArchivos: LectorArchivos,
    private val calificacionesApi: CalificacionesApi,
    private val cache: CacheRespuestas
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContenidoCursoUiState())
    val uiState: StateFlow<ContenidoCursoUiState> = _uiState.asStateFlow()

    private var horarioIdActual: Int = -1

    fun cargar(horarioId: Int) {
        horarioIdActual = horarioId
        val esProfesor = sesionEfectiva.rol() == Rol.PROFESOR
        val miEstudianteId = if (esProfesor) null else sesionEfectiva.entityId().takeIf { it > 0 }
        _uiState.value = ContenidoCursoUiState(isLoading = true, esProfesor = esProfesor, miEstudianteId = miEstudianteId)
        viewModelScope.launch {
            try {
                val clave = claveCache(sesionEfectiva.rol(), sesionEfectiva.entityId(), "contenido/$horarioId")
                val r = cache.leer(clave, CursoContenidoDetalleDto.serializer().nullable) {
                    if (esProfesor) contenidoApi.getContenidoProfesor(horarioId)
                    else estudianteApi.getContenidoEstudiante(horarioId)
                }
                val contenido = r.datos
                if (r.error == null || contenido != null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        contenido = contenido,
                        guardadoEnMs = r.guardadoEnMs
                    )
                    // Sin conexión las entregas tampoco cargarían: se omiten en vez de sumar otro error
                    if (!esProfesor && contenido != null && r.guardadoEnMs == null) cargarMisEntregas(contenido)
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = r.error)
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error cargando contenido", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    private suspend fun cargarMisEntregas(contenido: CursoContenidoDetalleDto) = coroutineScope {
        val tareaIds = contenido.semanas.flatMap { s -> s.tareas.map { it.id } }
        val entregas = tareaIds.map { id ->
            async {
                id to try {
                    estudianteApi.getMisArchivosTarea(id).body()?.data.orEmpty()
                } catch (e: Exception) {
                    Log.w("ContenidoCursoVM", "Error cargando mi entrega de la tarea $id", e)
                    emptyList()
                }
            }
        }.awaitAll().toMap()
        _uiState.value = _uiState.value.copy(misEntregas = entregas)
    }

    /** Lo que se puede publicar o pasar a borrador; [ruta] es el segmento del endpoint del profesor. */
    enum class Publicable(val ruta: String) {
        SEMANA("semana"), ARCHIVO_SEMANA("archivo"), TAREA("tarea"), ARCHIVO_TAREA("tarea-archivo"),
        // Archivo de la propia entrega del estudiante (endpoint de EstudianteCurso).
        MI_ENTREGA("")
    }

    /** Publica ([publicado] = true) o pasa a borrador; el backend valida que sea del usuario. */
    fun cambiarPublicacion(tipo: Publicable, id: Int, publicado: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val body = CambiarPublicacionRequest(publicado)
                val resp = if (tipo == Publicable.MI_ENTREGA) estudianteApi.cambiarPublicacionArchivoTarea(id, body)
                else contenidoApi.cambiarPublicacion(tipo.ruta, id, body)
                if (resp.isSuccessful) recargar()
                else _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error cambiando publicación", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    // ─── Nueva evaluación (Profesor) ──────────────────────────────────────────

    fun abrirNuevaEvaluacion(semana: CursoContenidoSemanaDto) {
        val contenidoId = _uiState.value.contenido?.id ?: return
        _uiState.value = _uiState.value.copy(evaluacionDialog = EvaluacionDialogState(semana), errorGuardado = null)
        viewModelScope.launch {
            try {
                val cupo = calificacionesApi.getCupoPeso(contenidoId).body()?.data?.cupoRestante
                _uiState.value.evaluacionDialog?.let {
                    _uiState.value = _uiState.value.copy(evaluacionDialog = it.copy(cupoRestante = cupo))
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error leyendo cupo de peso", e)
            }
        }
    }

    fun cerrarNuevaEvaluacion() {
        _uiState.value = _uiState.value.copy(evaluacionDialog = null, errorGuardado = null)
    }

    fun crearEvaluacion(titulo: String, tipo: String, pesoPorcentaje: Int?, fecha: String, esGrupal: Boolean, tareaId: Int?) {
        val dialog = _uiState.value.evaluacionDialog ?: return
        val contenidoId = _uiState.value.contenido?.id ?: return
        errorEvaluacion(titulo, pesoPorcentaje, fecha, dialog.cupoRestante)?.let {
            _uiState.value = _uiState.value.copy(errorGuardado = it)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = calificacionesApi.crearCalificacion(
                    CrearCalificacionDto(
                        cursoContenidoId = contenidoId,
                        tareaId = tareaId,
                        semanaId = dialog.semana.id,
                        titulo = titulo.trim(),
                        peso = pesoPorcentaje!! / 100.0,
                        fechaEvaluacion = fecha,
                        tipo = tipo,
                        esGrupal = esGrupal
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, evaluacionDialog = null)
                    recargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error creando evaluación", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    /** El estudiante quita un archivo de su propia entrega. */
    fun eliminarMiEntrega(archivoId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = estudianteApi.eliminarArchivoTarea(archivoId)
                if (resp.isSuccessful) recargar()
                else _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error eliminando mi entrega", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    // ─── Crear contenido (Profesor) ───────────────────────────────────────────

    fun crearContenido(numeroSemanas: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = contenidoApi.crearContenido(
                    CrearCursoContenidoRequest(horarioIdActual, numeroSemanas)
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, contenido = resp.body()?.data)
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error creando contenido", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    // ─── Editar semana (Profesor) ─────────────────────────────────────────────

    fun abrirEditorSemana(semana: CursoContenidoSemanaDto) {
        _uiState.value = _uiState.value.copy(semanaEditando = semana)
    }

    fun cerrarEditorSemana() {
        _uiState.value = _uiState.value.copy(semanaEditando = null, errorGuardado = null)
    }

    fun guardarSemana(semanaId: Int, titulo: String?, descripcion: String?, mensajeDocente: String?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = contenidoApi.actualizarSemana(
                    semanaId,
                    ActualizarSemanaRequest(
                        titulo = titulo?.takeIf { it.isNotBlank() },
                        descripcion = descripcion?.takeIf { it.isNotBlank() },
                        mensajeDocente = mensajeDocente?.takeIf { it.isNotBlank() }
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, semanaEditando = null)
                    recargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error guardando semana", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    // ─── Archivos semana ──────────────────────────────────────────────────────

    fun subirArchivoSemana(semanaId: Int, archivo: ArchivoRef) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val metadatos = lectorArchivos.metadatos(archivo)
                val url = uploadBlob(archivo, metadatos) ?: run {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = "Error al subir el archivo")
                    return@launch
                }
                val resp = if (_uiState.value.esProfesor) {
                    contenidoApi.registrarArchivoSemana(semanaId, RegistrarArchivoRequest(metadatos.nombre, url, metadatos.mimeType, metadatos.tamanoBytes, publicado = true))
                } else {
                    estudianteApi.registrarArchivoSemana(semanaId, RegistrarEstudianteArchivoRequest(metadatos.nombre, url, metadatos.mimeType, metadatos.tamanoBytes, publicado = true))
                }
                if (resp.isSuccessful) recargar()
                else _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error subiendo archivo de semana", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun eliminarArchivoSemana(archivoId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = contenidoApi.eliminarArchivoSemana(archivoId)
                if (resp.isSuccessful) recargar()
                else _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error eliminando archivo de semana", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    // ─── Tareas ───────────────────────────────────────────────────────────────

    fun abrirDialogTarea(semanaId: Int, tarea: CursoContenidoTareaDto? = null) {
        _uiState.value = _uiState.value.copy(tareaDialog = TareaDialogState(semanaId, tarea), errorGuardado = null)
    }

    fun cerrarDialogTarea() {
        _uiState.value = _uiState.value.copy(tareaDialog = null, errorGuardado = null)
    }

    fun guardarTarea(titulo: String, descripcion: String?, fechaLimite: String?, esGrupal: Boolean) {
        val dialog = _uiState.value.tareaDialog ?: return
        if (dialog.tarea == null && !fechaLimite.isNullOrBlank()) {
            try {
                val fecha = LocalDate.parse(fechaLimite)
                if (fecha < DateFormatters.hoyLocal()) {
                    _uiState.value = _uiState.value.copy(errorGuardado = "La fecha límite no puede ser anterior a hoy")
                    return
                }
            } catch (_: Exception) { }
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = if (dialog.tarea == null) {
                    contenidoApi.crearTarea(
                        dialog.semanaId,
                        CrearTareaRequest(titulo, descripcion?.takeIf { it.isNotBlank() }, fechaLimite?.takeIf { it.isNotBlank() }, esGrupal)
                    )
                } else {
                    contenidoApi.actualizarTarea(
                        dialog.tarea.id,
                        ActualizarTareaRequest(titulo, descripcion?.takeIf { it.isNotBlank() }, fechaLimite?.takeIf { it.isNotBlank() }, esGrupal, dialog.tarea.tipo, dialog.tarea.duracionMinutos)
                    )
                }
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, tareaDialog = null)
                    recargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error guardando tarea", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun eliminarTarea(tareaId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = contenidoApi.eliminarTarea(tareaId)
                if (resp.isSuccessful) recargar()
                else _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error eliminando tarea", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    // ─── Archivos tarea ───────────────────────────────────────────────────────

    fun subirArchivoTarea(tareaId: Int, archivo: ArchivoRef) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val metadatos = lectorArchivos.metadatos(archivo)
                val url = uploadBlob(archivo, metadatos) ?: run {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = "Error al subir el archivo")
                    return@launch
                }
                val resp = if (_uiState.value.esProfesor) {
                    contenidoApi.registrarArchivoTarea(tareaId, RegistrarArchivoRequest(metadatos.nombre, url, metadatos.mimeType, metadatos.tamanoBytes, publicado = true))
                } else {
                    estudianteApi.registrarArchivoTarea(tareaId, RegistrarEstudianteTareaArchivoRequest(metadatos.nombre, url, metadatos.mimeType, metadatos.tamanoBytes, publicado = true))
                }
                if (resp.isSuccessful) recargar()
                else _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error subiendo archivo de tarea", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun eliminarArchivoTarea(archivoId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = contenidoApi.eliminarArchivoTarea(archivoId)
                if (resp.isSuccessful) recargar()
                else _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error eliminando archivo de tarea", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    // ─── Entregas estudiantes (Profesor) ─────────────────────────────────────

    fun verEntregas() {
        val contenidoId = _uiState.value.contenido?.id ?: return
        _uiState.value = _uiState.value.copy(cargandoEntregas = true)
        viewModelScope.launch {
            try {
                val resp = contenidoApi.getArchivosEstudiantes(contenidoId)
                _uiState.value = _uiState.value.copy(
                    cargandoEntregas = false,
                    entregasDialog = if (resp.isSuccessful) resp.body()?.data else null
                )
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error cargando entregas estudiantes", e)
                _uiState.value = _uiState.value.copy(cargandoEntregas = false)
            }
        }
    }

    fun verEntregasTarea(tareaId: Int) {
        _uiState.value = _uiState.value.copy(cargandoEntregas = true)
        viewModelScope.launch {
            try {
                val resp = contenidoApi.getArchivosTareaEstudiantes(tareaId)
                _uiState.value = _uiState.value.copy(
                    cargandoEntregas = false,
                    entregasTareaDialog = if (resp.isSuccessful) resp.body()?.data else null
                )
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error cargando entregas tarea", e)
                _uiState.value = _uiState.value.copy(cargandoEntregas = false)
            }
        }
    }

    fun cerrarEntregas() {
        _uiState.value = _uiState.value.copy(entregasDialog = null, entregasTareaDialog = null)
    }

    // ─── Grupos de contenido ────────────────────────────────────────────────

    fun verGrupos() {
        val contenidoId = _uiState.value.contenido?.id ?: return
        _uiState.value = _uiState.value.copy(cargandoGrupos = true, errorGrupos = null)
        viewModelScope.launch {
            try {
                val resp = if (_uiState.value.esProfesor)
                    grupoApi.getGrupos(contenidoId)
                else
                    estudianteCursoApi.getGrupos(horarioIdActual)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(cargandoGrupos = false, gruposDialog = resp.body()?.data)
                } else {
                    _uiState.value = _uiState.value.copy(cargandoGrupos = false, errorGrupos = "Error ${resp.code()}")
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error cargando grupos", e)
                _uiState.value = _uiState.value.copy(cargandoGrupos = false, errorGrupos = e.message)
            }
        }
    }

    fun crearGrupo(nombre: String) {
        val contenidoId = _uiState.value.contenido?.id ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = grupoApi.crearGrupo(CrearGrupoRequest(contenidoId, nombre))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false)
                    verGrupos()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error creando grupo", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun actualizarGrupo(grupoId: Int, nombre: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = grupoApi.actualizarGrupo(grupoId, ActualizarGrupoRequest(nombre))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false)
                    verGrupos()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error actualizando grupo", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun eliminarGrupo(grupoId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = grupoApi.eliminarGrupo(grupoId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false)
                    verGrupos()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error eliminando grupo", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun asignarEstudiantes(grupoId: Int, estudianteIds: List<Int>) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = grupoApi.asignarEstudiantes(grupoId, AsignarEstudiantesGrupoRequest(estudianteIds))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false)
                    verGrupos()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error asignando estudiantes", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun removerEstudiante(grupoId: Int, estudianteId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
            try {
                val resp = grupoApi.removerEstudiante(grupoId, estudianteId)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false)
                    verGrupos()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error removiendo estudiante", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun calificarGruposLote(calificacionId: Int, request: com.aulafelis.app.data.network.dto.contenido.CalificarGruposLoteRequest) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = grupoApi.calificarGruposLote(calificacionId, request)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false)
                    recargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ContenidoCursoVM", "Error calificando grupos en lote", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message)
            }
        }
    }

    fun cerrarGrupos() {
        _uiState.value = _uiState.value.copy(gruposDialog = null, errorGrupos = null)
    }

    fun limpiarError() {
        _uiState.value = _uiState.value.copy(errorGuardado = null)
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private fun recargar() {
        if (horarioIdActual != -1) cargar(horarioIdActual)
    }

    private suspend fun uploadBlob(archivo: ArchivoRef, metadatos: ArchivoMetadatos): String? {
        // Se copia a temporal en vez de leer a memoria: los archivos de curso pueden ser grandes.
        val rutaTmp = lectorArchivos.copiarATemporal(archivo)

        return try {
            val resp = blobApi.uploadFile(
                rutaArchivo = rutaTmp,
                nombreArchivo = metadatos.nombre,
                mimeType = metadatos.mimeType,
                containerName = "curso-contenido",
                appendTimestamp = true,
            )
            if (resp.isSuccessful) resp.body()?.data?.url else null
        } catch (e: Exception) {
            Log.e("ContenidoCursoVM", "Error subiendo blob", e)
            null
        } finally {
            lectorArchivos.borrarTemporal(rutaTmp)
        }
    }

}
