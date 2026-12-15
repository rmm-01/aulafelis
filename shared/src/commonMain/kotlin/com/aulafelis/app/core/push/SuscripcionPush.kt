package com.aulafelis.app.core.push

/**
 * Suscripción a los topics de push, sin nombrar el proveedor.
 *
 * En Android lo cumple `LocalTopicManager` local en memoria; en iOS será APNs con FCM
 * encima (fase 6). `AuthRepositoryImpl` solo necesita "suscribe a este usuario" y "desuscríbelo",
 * y eso no depende de la tecnología — mismo criterio que [com.aulafelis.app.core.mensajeria.CanalChat].
 */
interface SuscripcionPush {

    suspend fun suscribir(rol: String, dni: String)

    suspend fun desuscribir(rol: String, dni: String)
}

/**
 * El nombre del topic, `"{rol_en_minusculas}_{dni}"`.
 *
 * Vive aquí y no en la implementación de Android porque es un **contrato con el backend**: es
 * el mismo string que arma `AulaFelis.API` al publicar. Si cada plataforma lo derivara por su
 * cuenta, iOS podría desviarse y el síntoma sería silencioso — no fallaría nada, simplemente
 * no llegarían notificaciones.
 */
fun topicPush(rol: String, dni: String): String = "${rol.lowercase()}_$dni"
