package com.aulafelis.app.core.informativo

import com.aulafelis.app.core.logging.Log
import com.aulafelis.app.data.network.api.ExplicacionesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

const val MENSAJE_EXPLICACION_GENERICA = "Todavía no hay una explicación cargada para este elemento."

/**
 * Estado de sesión del modo informativo (plan xrepo-96 en Kotlin) — equivalente a
 * `InformativeModeService` de aulafelis-web, pero sin DOM que escanear: acá cada elemento anclado se
 * registra/desregistra solo al entrar/salir de composición ([Modifier.anclaInformativa]), que es
 * el análogo directo de "montar"/"desmontar" en el árbol de la UI.
 *
 * A diferencia del web (un solo listener global en `document` con una lista de selectores
 * exentos), acá cada elemento maneja su propia intercepción de tap — no hace falta la lista de
 * exenciones ni el hold-to-bypass: lo que no está envuelto en `anclaInformativa` sigue
 * funcionando normal aunque el modo esté activo.
 *
 * Sin `CoroutineScope` propio a propósito, igual que [com.aulafelis.app.core.session.SessionManager]
 * y [com.aulafelis.app.core.session.ViewAsSessionHolder]: quien orquesta el refresco
 * (`ui/App.kt`, ver su `LaunchedEffect`) ya tiene uno ligado al ciclo de vida de la composición.
 *
 * Persistencia deliberadamente solo en memoria, igual que el web: es estado de sesión, no
 * preferencia de dispositivo — matar el proceso lo apaga.
 */
class ModoInformativoController(
    private val api: ExplicacionesApi
) {
    private val _activo = MutableStateFlow(false)
    val activo: StateFlow<Boolean> = _activo.asStateFlow()

    // Cuenta de referencias por ancla, no solo presencia: si dos elementos comparten el mismo
    // código (ej. un item de lista repetido) no hay que desregistrarla hasta que el último salga
    // de composición. Expuesto entero (no solo `.keys`) para que quien orquesta el refresco
    // (`ui/App.kt`) pueda derivar el `Set<String>` con los operadores de Flow que ya tiene a mano.
    private val _anclasRegistradas = MutableStateFlow<Map<String, Int>>(emptyMap())
    val anclasRegistradas: StateFlow<Map<String, Int>> = _anclasRegistradas.asStateFlow()

    private val _contenido = MutableStateFlow<Map<String, String>>(emptyMap())

    private val _callout = MutableStateFlow<String?>(null)
    val callout: StateFlow<String?> = _callout.asStateFlow()

    fun toggle() {
        _activo.update { !it }
        if (!_activo.value) desactivar()
    }

    fun registrarAncla(codigo: String) {
        _anclasRegistradas.update { it + (codigo to ((it[codigo] ?: 0) + 1)) }
    }

    fun desregistrarAncla(codigo: String) {
        _anclasRegistradas.update { actual ->
            val restantes = (actual[codigo] ?: 1) - 1
            if (restantes <= 0) actual - codigo else actual + (codigo to restantes)
        }
    }

    /** Llamado al tocar un elemento anclado mientras el modo está activo. */
    fun mostrarExplicacion(codigo: String) {
        _callout.value = _contenido.value[codigo] ?: MENSAJE_EXPLICACION_GENERICA
    }

    fun cerrarCallout() {
        _callout.value = null
    }

    /**
     * Pide al backend el texto resuelto (default + override por rol) de las anclas actualmente
     * registradas, en un solo batch. Sin anclas visibles, no hay nada que pedir. Un fallo de red
     * no rompe el modo — el interceptor cae al mensaje genérico para cualquier tap.
     */
    suspend fun refrescarContenido() {
        val anclas = _anclasRegistradas.value.keys.toList()
        if (anclas.isEmpty()) {
            _contenido.value = emptyMap()
            return
        }
        try {
            val resp = api.resolver(anclas)
            _contenido.value = if (resp.isSuccessful) resp.body()?.data ?: emptyMap() else emptyMap()
        } catch (e: Exception) {
            Log.w("ModoInformativo", "Error resolviendo explicaciones", e)
            _contenido.value = emptyMap()
        }
    }

    /** Contenido resuelto — expuesto para tests; la UI consume [callout], no esto directamente. */
    fun contenidoActual(): Map<String, String> = _contenido.value

    private fun desactivar() {
        _callout.value = null
        _contenido.value = emptyMap()
    }
}
