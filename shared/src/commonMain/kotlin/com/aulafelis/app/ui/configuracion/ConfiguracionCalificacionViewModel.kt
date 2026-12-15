package com.aulafelis.app.ui.configuracion

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.ConfiguracionCalificacionApi
import com.aulafelis.app.data.network.dto.configuracion.ActualizarConfiguracionCalificacionRequest
import com.aulafelis.app.data.network.dto.configuracion.ConfiguracionCalificacionListDto
import com.aulafelis.app.data.network.dto.configuracion.CrearConfiguracionCalificacionRequest
import com.aulafelis.app.data.network.dto.configuracion.CrearConfiguracionLiteralRequest
import com.aulafelis.app.data.network.extensions.errorMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.aulafelis.app.core.util.DateFormatters

@Stable
data class ConfigCalificacionUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val configuraciones: List<ConfiguracionCalificacionListDto> = emptyList(),
    val nivelSeleccionado: String = "Primaria",
    val anioSeleccionado: Int = DateFormatters.hoyLocal().year,
    val dialogAbierto: Boolean = false,
    val editando: ConfiguracionCalificacionListDto? = null,
    val guardando: Boolean = false,
    val errorGuardado: String? = null,
    val mensajeExito: String? = null
) {
    val configActual: ConfiguracionCalificacionListDto?
        get() = configuraciones.find { it.nivel.equals(nivelSeleccionado, ignoreCase = true) }
}

class ConfiguracionCalificacionViewModel(
    private val api: ConfiguracionCalificacionApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConfigCalificacionUiState(isLoading = true))
    val uiState: StateFlow<ConfigCalificacionUiState> = _uiState.asStateFlow()

    init { cargar() }

    fun cargar() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val resp = api.listarPorAnio(_uiState.value.anioSeleccionado)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        configuraciones = resp.body()?.data ?: emptyList()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ConfigCalifVM", "Error cargando configuraciones", e)
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Error de conexión")
            }
        }
    }

    fun cambiarNivel(nivel: String) {
        _uiState.value = _uiState.value.copy(nivelSeleccionado = nivel)
    }

    fun cambiarAnio(anio: Int) {
        _uiState.value = _uiState.value.copy(anioSeleccionado = anio)
        cargar()
    }

    fun abrirDialogCrear() {
        _uiState.value = _uiState.value.copy(
            dialogAbierto = true,
            editando = null,
            errorGuardado = null
        )
    }

    fun abrirDialogEditar(config: ConfiguracionCalificacionListDto) {
        _uiState.value = _uiState.value.copy(
            dialogAbierto = true,
            editando = config,
            errorGuardado = null
        )
    }

    fun cerrarDialog() {
        _uiState.value = _uiState.value.copy(
            dialogAbierto = false,
            editando = null,
            errorGuardado = null
        )
    }

    fun crear(
        nivel: String,
        tipoCalificacion: String,
        notaMinAprobatoria: Double?,
        literales: List<CrearConfiguracionLiteralRequest>
    ) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val request = CrearConfiguracionCalificacionRequest(
                    nivel = nivel,
                    tipoCalificacion = tipoCalificacion,
                    notaMinAprobatoria = notaMinAprobatoria,
                    anio = _uiState.value.anioSeleccionado,
                    literales = literales
                )
                val resp = api.crear(request)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, mensajeExito = "Configuración creada")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ConfigCalifVM", "Error creando configuración", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun actualizar(
        id: Int,
        tipoCalificacion: String,
        notaMinAprobatoria: Double?,
        literales: List<CrearConfiguracionLiteralRequest>
    ) {
        _uiState.value = _uiState.value.copy(guardando = true, errorGuardado = null)
        viewModelScope.launch {
            try {
                val request = ActualizarConfiguracionCalificacionRequest(
                    tipoCalificacion = tipoCalificacion,
                    notaMinAprobatoria = notaMinAprobatoria,
                    literales = literales
                )
                val resp = api.actualizar(id, request)
                if (resp.isSuccessful) {
                    _uiState.value = _uiState.value.copy(guardando = false, dialogAbierto = false, editando = null, mensajeExito = "Configuración actualizada")
                    cargar()
                } else {
                    _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = resp.errorMessage())
                }
            } catch (e: Exception) {
                Log.w("ConfigCalifVM", "Error actualizando configuración", e)
                _uiState.value = _uiState.value.copy(guardando = false, errorGuardado = e.message ?: "Error")
            }
        }
    }

    fun limpiarMensajeExito() {
        _uiState.value = _uiState.value.copy(mensajeExito = null)
    }

    companion object {
        val NIVELES = listOf("Inicial", "Primaria", "Secundaria")
        val TIPOS_CALIFICACION = listOf("NUMERICO", "LITERAL")

        /**
         * Valida los rangos [notaMinima, notaMaxima] de una escala de literales: que ninguno esté
         * invertido (mínima > máxima) y que no se solapen entre sí. Sin esto, una escala mal
         * cargada desde el formulario nunca podría mapear una nota numérica a un literal
         * (AD/A/B/C) de forma inequívoca. Puro y sin red — se valida en cliente antes de guardar,
         * el mismo criterio que aplica `aulafelis-web` (`rangoError`, brief 521).
         *
         * Literales sin ambos extremos cargados se ignoran: pueden guardarse a medio llenar y el
         * backend ya valida lo que sea obligatorio.
         */
        fun errorRangoLiterales(
            tipoCalificacion: String,
            literales: List<CrearConfiguracionLiteralRequest>
        ): String? {
            if (tipoCalificacion != "LITERAL") return null

            val rangos = literales.filter { it.notaMinima != null && it.notaMaxima != null }

            rangos.firstOrNull { it.notaMinima!! > it.notaMaxima!! }?.let {
                return "El rango de \"${it.letra.ifBlank { "(sin letra)" }}\" tiene la nota mínima mayor que la máxima."
            }

            for (i in rangos.indices) {
                for (j in i + 1 until rangos.size) {
                    val a = rangos[i]
                    val b = rangos[j]
                    if (a.notaMinima!! <= b.notaMaxima!! && b.notaMinima!! <= a.notaMaxima!!) {
                        return "Los rangos de \"${a.letra.ifBlank { "(sin letra)" }}\" y \"${b.letra.ifBlank { "(sin letra)" }}\" se solapan."
                    }
                }
            }
            return null
        }
    }
}
