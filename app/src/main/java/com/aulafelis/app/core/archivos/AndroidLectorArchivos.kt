package com.aulafelis.app.core.archivos

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException

/**
 * Implementación Android de [LectorArchivos]: traduce un [ArchivoRef] al `content://` Uri
 * que envuelve y lo lee con el `ContentResolver`.
 */
class AndroidLectorArchivos(
    private val context: Context,
) : LectorArchivos {

    override suspend fun metadatos(ref: ArchivoRef): ArchivoMetadatos = withContext(Dispatchers.IO) {
        val uri = ref.uri()
        var nombre = "archivo"
        var tamano: Long? = null
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) nombre = cursor.getString(nameIdx) ?: "archivo"
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) tamano = cursor.getLong(sizeIdx)
            }
        }
        ArchivoMetadatos(
            nombre = nombre,
            mimeType = context.contentResolver.getType(uri) ?: MimeTypes.BINARIO,
            tamanoBytes = tamano,
        )
    }

    override suspend fun leerBytes(ref: ArchivoRef): ByteArray = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(ref.uri())?.use { it.readBytes() }
            ?: throw FileNotFoundException("No se pudo abrir el archivo: ${ref.valor}")
    }

    override suspend fun copiarATemporal(ref: ArchivoRef): String = withContext(Dispatchers.IO) {
        val entrada = context.contentResolver.openInputStream(ref.uri())
            ?: throw FileNotFoundException("No se pudo abrir el archivo: ${ref.valor}")
        val destino = File.createTempFile("upload_", null, context.cacheDir)
        entrada.use { origen -> destino.outputStream().use { origen.copyTo(it) } }
        destino.absolutePath
    }

    override suspend fun borrarTemporal(ruta: String) {
        withContext(Dispatchers.IO) { File(ruta).delete() }
    }

    private fun ArchivoRef.uri(): Uri = Uri.parse(valor)
}
