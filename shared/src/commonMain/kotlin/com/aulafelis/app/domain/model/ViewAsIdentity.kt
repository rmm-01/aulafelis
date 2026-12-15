package com.aulafelis.app.domain.model

/**
 * Identidad que un administrativo está suplantando con "ver como".
 *
 * Vive en el dominio y no junto a `ViewAsSessionHolder` porque el cliente HTTP la necesita para
 * escribir las cabeceras `X-View-As-*`, y ese cliente es `commonMain`. El holder que la persiste
 * sí es de plataforma (DataStore en Android).
 */
data class ViewAsIdentity(
    val entityId: Int,
    val rol: String,
    val nombreCompleto: String
)
