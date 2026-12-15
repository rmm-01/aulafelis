package com.aulafelis.app.core.push

/**
 * Implementación local de [SuscripcionPush] para la demo sin servicios externos.
 * Mantiene las suscripciones en memoria; el formato del topic vive en [topicPush].
 */
class LocalTopicManager : SuscripcionPush {
    private val suscritos = mutableSetOf<String>()

    override suspend fun suscribir(rol: String, dni: String) {
        synchronized(suscritos) { suscritos.add(topicPush(rol, dni)) }
    }

    override suspend fun desuscribir(rol: String, dni: String) {
        synchronized(suscritos) { suscritos.remove(topicPush(rol, dni)) }
    }
}
