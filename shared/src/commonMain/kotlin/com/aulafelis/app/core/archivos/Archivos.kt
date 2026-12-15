package com.aulafelis.app.core.archivos

import kotlin.jvm.JvmInline

/**
 * Abstracciones de archivos, sin tipos de Android.
 *
 * Los ViewModels deciden **qué** archivo leer o mostrar; **cómo** se hace es cosa de la
 * plataforma. Así la lógica puede pasar a `commonMain` en la migración a Kotlin
 * Multiplatform (ver `.claude/context/kmp-migration.md`) sin arrastrar `Context`, `Uri`
 * ni `Intent`.
 */

/**
 * Referencia opaca a un archivo que el usuario eligió en un selector.
 *
 * En Android envuelve el `content://` Uri serializado; en iOS envolvería la URL del
 * documento. Los ViewModels nunca lo interpretan — solo lo pasan a [LectorArchivos].
 */
@JvmInline
value class ArchivoRef(val valor: String)

data class ArchivoMetadatos(
    val nombre: String,
    val mimeType: String,
    /** Null cuando la plataforma no lo informa. */
    val tamanoBytes: Long?,
)

interface LectorArchivos {

    suspend fun metadatos(ref: ArchivoRef): ArchivoMetadatos

    /** Carga el archivo entero en memoria. Solo para archivos pequeños. */
    suspend fun leerBytes(ref: ArchivoRef): ByteArray

    /**
     * Copia el contenido a un archivo temporal y devuelve su ruta, sin cargarlo en
     * memoria. Quien lo pide es responsable de borrarlo con [borrarTemporal].
     */
    suspend fun copiarATemporal(ref: ArchivoRef): String

    /**
     * Borra el temporal que devolvió [copiarATemporal]. Existe para que quien sube un archivo
     * pueda limpiar sin tocar `java.io.File`, que no está en `commonMain`.
     */
    suspend fun borrarTemporal(ruta: String)
}

interface VisorArchivos {

    /**
     * Guarda [bytes] con el nombre [nombre] y lo abre con la aplicación que el sistema
     * tenga asociada a [mimeType].
     */
    suspend fun abrirDescarga(bytes: ByteArray, nombre: String, mimeType: String)

    /** Abre [url] en el navegador o en la app que la reclame. */
    fun abrirUrl(url: String)
}

/** MIME types que usan las descargas de la app. */
object MimeTypes {
    const val PDF = "application/pdf"
    const val EXCEL = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val BINARIO = "application/octet-stream"
}
