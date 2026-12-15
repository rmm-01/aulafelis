package com.aulafelis.app.core.util

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH

/**
 * El `actual` de Darwin. **Sin este archivo `iosMain` ni siquiera enlaza**: un `expect` sin
 * `actual` es error de compilación, no algo que falle en runtime.
 *
 * `CC_SHA256` viene de CommonCrypto, que forma parte de `libSystem` — no hay que añadir ninguna
 * dependencia ni un `.def` de cinterop; el paquete `platform.CoreCrypto` ya lo trae el compilador.
 *
 * `usePinned` fija los dos arrays para que el recolector de basura de Kotlin/Native no los mueva
 * mientras C escribe en ellos. Es el equivalente de `GC.KeepAlive`, y omitirlo produce corrupción
 * que aparece de forma intermitente y bajo carga — el peor tipo de bug.
 *
 * El guard del array vacío no es defensivo por costumbre: `addressOf(0)` sobre un array de tamaño
 * 0 lanza `IndexOutOfBoundsException`. Hoy el único llamador es el plugin `Idempotencia`, que
 * hashea `método:URL:body` y nunca pasa vacío, pero la firma no lo garantiza.
 */
@OptIn(ExperimentalForeignApi::class)
actual fun sha256(bytes: ByteArray): ByteArray {
    val digest = UByteArray(CC_SHA256_DIGEST_LENGTH)

    if (bytes.isEmpty()) {
        digest.usePinned { salida ->
            CC_SHA256(null, 0u, salida.addressOf(0))
        }
        return digest.toByteArray()
    }

    bytes.usePinned { entrada ->
        digest.usePinned { salida ->
            CC_SHA256(entrada.addressOf(0), bytes.size.convert(), salida.addressOf(0))
        }
    }
    return digest.toByteArray()
}
