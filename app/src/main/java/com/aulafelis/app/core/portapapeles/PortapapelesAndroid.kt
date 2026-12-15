package com.aulafelis.app.core.portapapeles

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/**
 * La cara Android de [Portapapeles].
 *
 * No usa `LocalClipboard` de Compose sino el servicio del sistema, porque la interfaz no es
 * composable: se inyecta por Koin y se llama desde un `onClick`.
 */
class PortapapelesAndroid(private val context: Context) : Portapapeles {
    override fun copiar(texto: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("aulafelis", texto))
    }
}
