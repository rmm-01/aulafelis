package com.aulafelis.app.core.archivos

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Implementación Android de [VisorArchivos]. En la migración a KMP este archivo pasa a
 * `androidMain` y su equivalente iOS (`UIActivityViewController` / `UIApplication.open`)
 * a `iosMain`.
 */
class AndroidVisorArchivos(
    private val context: Context,
) : VisorArchivos {

    override suspend fun abrirDescarga(bytes: ByteArray, nombre: String, mimeType: String) {
        val uri = withContext(Dispatchers.IO) {
            val file = File(context.cacheDir, nombre)
            file.writeBytes(bytes)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
        context.startActivity(
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                // NEW_TASK es obligatorio: se lanza desde el Context de aplicación.
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    override fun abrirUrl(url: String) {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}
