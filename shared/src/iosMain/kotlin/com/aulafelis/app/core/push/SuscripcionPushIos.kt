package com.aulafelis.app.core.push

import com.aulafelis.app.core.logging.Log

/**
 * Andamiaje de la fase 6 — **provisional**: no suscribe a nada, solo deja rastro en el log.
 *
 * Es un no-op y no un `TODO()` a propósito: `AuthRepositoryImpl` llama a [suscribir] dentro del
 * login. Con `TODO()` no se podría iniciar sesión en el simulador, y el push es justo lo último
 * que se quiere depurar el primer día.
 *
 * **Implementación futura**: SDK nativo de notificaciones (APNs) en iOS. Es lo que hace que este punto sea de días y no de horas.
 *
 * El nombre del topic **no se arma aquí**: sale de `topicPush(rol, dni)`, en `commonMain`, porque
 * es contrato con el backend. Un desvío en iOS no daría error, simplemente no llegarían avisos.
 */
class SuscripcionPushNoOp : SuscripcionPush {

    override suspend fun suscribir(rol: String, dni: String) {
        Log.w("PushIos", "Sin implementar: suscribir a ${topicPush(rol, dni)}")
    }

    override suspend fun desuscribir(rol: String, dni: String) {
        Log.w("PushIos", "Sin implementar: desuscribir de ${topicPush(rol, dni)}")
    }
}
