package com.aulafelis.app.core.network

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Andamiaje de la fase 6 — **provisional**: dice siempre que hay conexión.
 *
 * Con esto el `IndicadorConexion` nunca aparece y la app se comporta como si la red estuviera bien.
 * Es el fallo seguro para un andamiaje: lo contrario —asumir que no hay red— dejaría un banner
 * permanente que haría dudar de todo lo demás.
 *
 * **Implementación real**: `NWPathMonitor` de Network.framework, envuelto en un `callbackFlow`.
 * El equivalente Android es `ConnectivityObserver`, que usa
 * `ConnectivityManager.registerNetworkCallback` y emite el estado inicial al suscribirse — hay que
 * hacer lo mismo aquí, porque `NWPathMonitor` no notifica hasta el primer cambio.
 */
class EstadoConexionSiempreEnLinea : EstadoConexion {
    override val enLinea: Flow<Boolean> = flowOf(true)
}
