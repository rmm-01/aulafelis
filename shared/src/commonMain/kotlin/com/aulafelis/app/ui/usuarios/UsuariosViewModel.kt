package com.aulafelis.app.ui.usuarios

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.core.session.Sesion
import com.aulafelis.app.data.network.api.UsuariosApi
import com.aulafelis.app.data.network.dto.usuarios.ActualizarUsuarioRequest
import com.aulafelis.app.data.network.dto.usuarios.CambiarEstadoRequest
import com.aulafelis.app.data.network.dto.usuarios.CrearUsuarioRequest
import com.aulafelis.app.data.network.dto.usuarios.UsuarioDetalleDto
import com.aulafelis.app.data.network.dto.usuarios.UsuarioListItemDto
import com.aulafelis.app.data.network.dto.usuarios.UsuariosStatsDto
import com.aulafelis.app.data.network.dto.usuarios.CredencialExportDto
import com.aulafelis.app.data.network.dto.usuarios.ImportarEstudiantesRequest
import com.aulafelis.app.data.network.dto.usuarios.ImportarEstudiantesResponseDto
import com.aulafelis.app.data.network.dto.usuarios.CorreoApoderadoRepetidoDto
import com.aulafelis.app.data.network.dto.usuarios.SedeSimpleDto

import com.aulafelis.app.domain.model.Rol
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import com.aulafelis.app.data.network.extensions.errorMessage
import androidx.compose.runtime.Stable

@Stable
data class UsuariosUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val todos: List<UsuarioListItemDto> = emptyList(),
    val stats: UsuariosStatsDto? = null,
    val toggleando: Set<Int> = emptySet(),
    val detalleUsuario: UsuarioDetalleDto? = null,
    val cargandoDetalle: Boolean = false,
    val dialogAbierto: Boolean = false,
    val editandoUsuario: UsuarioDetalleDto? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val operandoId: Int? = null,
    val mensajeExito: String? = null,
    val dniExiste: Boolean? = null,
    val verificandoDni: Boolean = false,
    val credenciales: List<CredencialExportDto> = emptyList(),
    val exportando: Boolean = false,
    val importando: Boolean = false,
    val importResult: ImportarEstudiantesResponseDto? = null,
    val correosRepetidos: List<CorreoApoderadoRepetidoDto> = emptyList(),
    val sedes: List<SedeSimpleDto> = emptyList()
) {
    val statsEfectivas: UsuariosStatsDto get() = stats ?: computarStats()

    private fun computarStats(): UsuariosStatsDto {
        val activos = todos.filter { it.estado }
        return UsuariosStatsDto(
            total = todos.size,
            directores = todos.count { it.rol == Rol.DIRECTOR },
            asistentesAdmin = todos.count { it.rol == Rol.ASISTENTE_ADMINISTRATIVO },
            promotores = todos.count { it.rol == Rol.PROMOTOR },
            coordinadores = todos.count { it.rol == Rol.COORDINADOR_ACADEMICO },
            profesores = todos.count { it.rol == Rol.PROFESOR },
            estudiantes = todos.count { it.rol == Rol.ESTUDIANTE },
            apoderados = todos.count { it.rol == Rol.APODERADO }
        )
    }
}

val ROLES_FILTRO = listOf(
    null to "Todos los roles",
    Rol.DIRECTOR to "Director",
    Rol.ASISTENTE_ADMINISTRATIVO to "Asistente Admin.",
    Rol.PROMOTOR to "Promotor",
    Rol.COORDINADOR_ACADEMICO to "Coordinador",
    Rol.PROFESOR to "Profesor",
    Rol.ESTUDIANTE to "Estudiante",
    Rol.APODERADO to "Apoderado"
)

@OptIn(FlowPreview::class)
class UsuariosViewModel(
    private val api: UsuariosApi,
    private val sesion: Sesion
) : ViewModel() {

    private val _uiState = MutableStateFlow(UsuariosUiState(isLoading = true))
    val uiState: StateFlow<UsuariosUiState> = _uiState.asStateFlow()

    private var verificacionDni: Job? = null

    // Mismo grupo que CursosVM/HorarioVM/EventosVM. El Administrador faltaba aquí: entraba a la
    // pantalla (el menú la gatea por capability) pero no veía crear/editar/eliminar.
    val puedeEditar: Boolean get() = sesion.getRol() in Rol.ADMINISTRATIVOS

    /** INV-S09: solo un Administrador puede crear o asignar el rol Administrador (el backend
     * responde 403 si otro lo intenta); al resto ni se le ofrece. */
    val rolesAsignables: List<String> get() =
        if (sesion.getRol() == Rol.ADMINISTRADOR) Rol.TODOS else Rol.TODOS - Rol.ADMINISTRADOR

    // Filtros
    val busqueda = MutableStateFlow("")
    val rolFiltro = MutableStateFlow<String?>(null)
    val estadoFiltro = MutableStateFlow<Boolean?>(null)  // null = todos

    // Lista filtrada en cliente
    val listaFiltrada: StateFlow<List<UsuarioListItemDto>> = combine(
        uiState.map { it.todos },
        busqueda.debounce(300),
        rolFiltro,
        estadoFiltro
    ) { todos, busq, rol, estado ->
        todos.filter { u ->
            val matchBusq = busq.isBlank() ||
                u.nombreCompleto.contains(busq, ignoreCase = true) ||
                u.dni?.contains(busq) == true ||
                u.correo?.contains(busq, ignoreCase = true) == true ||
                u.id.toString() == busq.trim()
            val matchRol = rol == null || u.rol == rol
            val matchEstado = estado == null || u.estado == estado
            matchBusq && matchRol && matchEstado
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            val mensajePendiente = _uiState.value.mensajeExito
            _uiState.value = UsuariosUiState(isLoading = true, mensajeExito = mensajePendiente)
            try {
                val statsResp = try { api.getEstadisticas() } catch (e: Exception) { Log.w("UsuariosVM", "Error cargando estadísticas usuarios", e); null }
                val stats = if (statsResp?.isSuccessful == true) statsResp.body()?.data else null
                val sedesResp = try { api.getSedes() } catch (e: Exception) { Log.w("UsuariosVM", "Error cargando sedes", e); null }
                val sedes = if (sedesResp?.isSuccessful == true) sedesResp.body()?.data ?: emptyList() else emptyList()

                val resp = api.listar(pageSize = 500)
                if (resp.isSuccessful) {
                    _uiState.value = UsuariosUiState(
                        todos = resp.body()?.data ?: emptyList(),
                        stats = stats,
                        sedes = sedes,
                        mensajeExito = mensajePendiente
                    )
                } else {
                    _uiState.value = UsuariosUiState(error = resp.errorMessage(), mensajeExito = mensajePendiente)
                }
            } catch (e: Exception) {
                Log.w("UsuariosVM", "Error cargando usuarios", e)
                _uiState.value = UsuariosUiState(error = e.message ?: "Error de conexión")
            }
        }
    }

    fun cargarDetalle(rol: String, id: Int) {
        _uiState.value = _uiState.value.copy(cargandoDetalle = true, detalleUsuario = null)
        viewModelScope.launch {
            try {
                val resp = api.getDetalle(rol, id)
                _uiState.value = _uiState.value.copy(
                    cargandoDetalle = false,
                    detalleUsuario = if (resp.isSuccessful) resp.body()?.data else null
                )
            } catch (e: Exception) {
                Log.w("UsuariosVM", "Error cargando detalle usuario", e)
                _uiState.value = _uiState.value.copy(cargandoDetalle = false)
            }
        }
    }

    fun cerrarDetalle() {
        _uiState.value = _uiState.value.copy(detalleUsuario = null)
    }

    val sedeId: Int get() = sesion.getSedeId().let { if (it == -1) 1 else it }

    fun abrirDialogCrear() {
        _uiState.value = _uiState.value.copy(dialogAbierto = true, editandoUsuario = null, errorGuardado = null)
    }

    fun abrirDialogEditar(usuario: UsuarioListItemDto) {
        _uiState.value = _uiState.value.copy(cargandoDetalle = true)
        viewModelScope.launch {
            try {
                val resp = api.getDetalle(usuario.rol, usuario.id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        cargandoDetalle = false,
                        dialogAbierto = true,
                        editandoUsuario = resp.body()?.data,
                        errorGuardado = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(cargandoDetalle = false)
                }
            } catch (e: Exception) {
                Log.w("UsuariosVM", "Error cargando detalle para editar", e)
                _uiState.value = _uiState.value.copy(cargandoDetalle = false)
            }
        }
    }

    fun cerrarDialogCrud() {
        _uiState.value = _uiState.value.copy(dialogAbierto = false, editandoUsuario = null, errorGuardado = null)
    }

    fun crear(request: CrearUsuarioRequest) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.crear(request)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, mensajeExito = "Usuario creado")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("UsuariosVM", "Error creando usuario", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun actualizar(rol: String, id: Int, request: ActualizarUsuarioRequest) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.actualizar(rol, id, request)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, editandoUsuario = null, mensajeExito = "Usuario actualizado")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("UsuariosVM", "Error actualizando usuario", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun eliminar(usuario: UsuarioListItemDto) {
        if (_uiState.value.operandoId == usuario.id) return
        _uiState.value = _uiState.value.copy(operandoId = usuario.id)
        viewModelScope.launch {
            try {
                val resp = api.eliminar(usuario.rol, usuario.id)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(operandoId = null, mensajeExito = "Usuario eliminado")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("UsuariosVM", "Error eliminando usuario", e)
                _uiState.value = _uiState.value.copy(operandoId = null, errorGuardado = e.message ?: "Error")
            }
        }
    }

    /** Se llama en cada tecla del DNI: la verificación anterior se cancela para que una respuesta vieja no pise a la nueva. */
    fun verificarDni(rol: String, dni: String, exceptoId: Int? = null) {
        verificacionDni?.cancel()
        if (dni.length != 8) {
            _uiState.value = _uiState.value.copy(dniExiste = null, verificandoDni = false)
            return
        }
        _uiState.value = _uiState.value.copy(verificandoDni = true, dniExiste = null)
        verificacionDni = viewModelScope.launch {
            try {
                val resp = api.verificarDni(rol, dni, exceptoId)
                val existe = if (resp.isSuccessful) resp.body()?.data ?: false else false
                _uiState.value = _uiState.value.copy(verificandoDni = false, dniExiste = existe)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("UsuariosVM", "Error verificando DNI", e)
                _uiState.value = _uiState.value.copy(verificandoDni = false, dniExiste = null)
            }
        }
    }

    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }

    fun limpiarErrorGuardado() {
        _uiState.value = _uiState.value.copy(errorGuardado = null)
    }

    fun toggleEstado(usuario: UsuarioListItemDto) {
        val id = usuario.id
        if (_uiState.value.toggleando.contains(id)) return
        val nuevoEstado = !usuario.estado
        _uiState.value = _uiState.value.copy(toggleando = _uiState.value.toggleando + id)
        viewModelScope.launch {
            try {
                val resp = api.toggleEstado(usuario.rol, id, CambiarEstadoRequest(nuevoEstado))
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        todos = _uiState.value.todos.map { u ->
                            if (u.id == id) u.copy(estado = nuevoEstado) else u
                        },
                        toggleando = _uiState.value.toggleando - id,
                        mensajeExito = "Estado actualizado"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(toggleando = _uiState.value.toggleando - id)
                }
            } catch (e: Exception) {
                Log.w("UsuariosVM", "Error toggle estado usuario $id", e)
                _uiState.value = _uiState.value.copy(toggleando = _uiState.value.toggleando - id)
            }
        }
    }

    fun exportarCredenciales(rol: String, anio: Int? = null) {
        _uiState.value = _uiState.value.copy(exportando = true)
        viewModelScope.launch {
            try {
                val resp = api.exportarCredenciales(rol, anio)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        exportando = false,
                        credenciales = resp.body()?.data ?: emptyList(),
                        mensajeExito = "Credenciales exportadas"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(exportando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("UsuariosVM", "Error exportando credenciales", e)
                _uiState.value = _uiState.value.copy(exportando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun importarEstudiantes(request: ImportarEstudiantesRequest) {
        _uiState.value = _uiState.value.copy(importando = true, importResult = null, errorGuardado = null)
        viewModelScope.launch {
            try {
                val resp = api.importarEstudiantes(request)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        importando = false,
                        importResult = resp.body()?.data,
                        mensajeExito = "Importación completada"
                    )
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(importando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("UsuariosVM", "Error importando estudiantes", e)
                _uiState.value = _uiState.value.copy(importando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun cargarCorreosRepetidos() {
        viewModelScope.launch {
            try {
                val resp = api.getCorreosRepetidos()
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(correosRepetidos = resp.body()?.data ?: emptyList())
                }
            } catch (e: Exception) {
                Log.w("UsuariosVM", "Error cargando correos repetidos", e)
            }
        }
    }

    fun limpiarImportResult() {
        _uiState.value = _uiState.value.copy(importResult = null)
    }
}
