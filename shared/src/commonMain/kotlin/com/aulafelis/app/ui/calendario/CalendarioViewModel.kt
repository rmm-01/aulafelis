package com.aulafelis.app.ui.calendario

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.EventosCalendarioApi
import com.aulafelis.app.data.network.dto.sistema.EventoCalendarioDto
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.aulafelis.app.core.util.DateFormatters

@Stable
data class CalendarioUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val eventos: List<EventoCalendarioDto> = emptyList(),
    val anioSeleccionado: Int = DateFormatters.hoyLocal().year,
    val mesSeleccionado: Int? = null
)

@OptIn(FlowPreview::class)
class CalendarioViewModel(
    private val api: EventosCalendarioApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarioUiState(isLoading = true))
    val uiState: StateFlow<CalendarioUiState> = _uiState.asStateFlow()

    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    val listaFiltrada: StateFlow<List<EventoCalendarioDto>> = combine(
        uiState.map { it.eventos },
        _busqueda.debounce(300),
        uiState.map { it.mesSeleccionado }
    ) { eventos, busq, mes ->
        eventos.filter { e ->
            val matchBusq = busq.isBlank() ||
                e.titulo.contains(busq, ignoreCase = true) ||
                e.descripcion?.contains(busq, ignoreCase = true) == true
            val matchMes = mes == null || e.fechaInicio.let { fecha ->
                try {
                    val m = fecha.substring(5, 7).toInt()
                    m == mes
                } catch (_: Exception) { true }
            }
            matchBusq && matchMes
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = api.getEventosActivos(_uiState.value.anioSeleccionado)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        eventos = resp.body()?.data ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("CalendarioVM", "Error cargando eventos", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun buscar(query: String) { _busqueda.value = query }

    fun cambiarAnio(anio: Int) {
        _uiState.value = _uiState.value.copy(anioSeleccionado = anio)
        cargar()
    }

    fun filtrarMes(mes: Int?) {
        _uiState.value = _uiState.value.copy(mesSeleccionado = mes)
    }
}
