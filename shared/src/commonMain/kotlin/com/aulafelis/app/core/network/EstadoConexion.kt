package com.aulafelis.app.core.network

import kotlinx.coroutines.flow.Flow

/**
 * Si el dispositivo tiene internet, como flujo.
 *
 * Mismo patron que [com.aulafelis.app.core.mensajeria.CanalChat] y
 * [com.aulafelis.app.core.push.SuscripcionPush]: la UI compartida solo necesita saber
 * *si* hay conexion, no como se averigua. En Android lo implementa `ConnectivityObserver` con
 * `ConnectivityManager.registerNetworkCallback`; en iOS sera `NWPathMonitor`.
 */
interface EstadoConexion {
    val enLinea: Flow<Boolean>
}
