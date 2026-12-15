package com.aulafelis.app.core.util

/**
 * SHA-256 de [bytes]. Primer `expect` del proyecto.
 *
 * La stdlib de Kotlin no trae hashing: `java.security.MessageDigest` es de la JVM y en Darwin el
 * equivalente es `CC_SHA256` de CommonCrypto. Como el algoritmo está fijado por el backend —la
 * `X-Idempotency-Key` que compara es un SHA-256— no hay forma de esquivarlo, solo de aislarlo.
 *
 * Es una función suelta y no una interfaz a propósito: no tiene estado ni hay razón para
 * sustituirla en un test, así que `expect/actual` es más barato que inyectarla.
 */
expect fun sha256(bytes: ByteArray): ByteArray
