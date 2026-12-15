package com.aulafelis.app.core.archivos

/**
 * Andamiaje de la fase 6: leer y mostrar archivos en iOS.
 *
 * Los ViewModels ya están escritos contra estas dos interfaces y no conocen `Context`, `Uri` ni
 * `Intent`; lo que falta es solo el otro extremo.
 */

/**
 * **Implementación real**: `NSFileManager` + `NSData`.
 *
 * [ArchivoRef] envuelve un `String` opaco. En Android es un `content://` serializado; aquí lo
 * natural es la URL absoluta del documento (`NSURL.absoluteString`). Quien lo produce es
 * [SelectorArchivos], así que ambos tienen que acordar el mismo formato — es el único punto donde
 * el valor se interpreta.
 *
 * La trampa de iOS: los documentos que devuelve `UIDocumentPicker` llegan **en un sandbox de
 * seguridad**. Hay que envolver la lectura en `startAccessingSecurityScopedResource()` /
 * `stopAccessingSecurityScopedResource()`, o la lectura falla con un error de permisos aunque la
 * ruta sea correcta. No hay equivalente Android de esto.
 */
class LectorArchivosIos : LectorArchivos {

    override suspend fun metadatos(ref: ArchivoRef): ArchivoMetadatos =
        TODO("Fase 6: NSFileManager.attributesOfItemAtPath + UTType para el mimeType")

    override suspend fun leerBytes(ref: ArchivoRef): ByteArray =
        TODO("Fase 6: NSData.dataWithContentsOfURL → ByteArray")

    override suspend fun copiarATemporal(ref: ArchivoRef): String =
        TODO("Fase 6: copiar a NSTemporaryDirectory() y devolver la ruta")

    override suspend fun borrarTemporal(ruta: String) =
        TODO("Fase 6: NSFileManager.removeItemAtPath")
}

/**
 * **Implementación real**: `UIActivityViewController` para [abrirDescarga] y
 * `UIApplication.sharedApplication.openURL` para [abrirUrl].
 *
 * [abrirDescarga] recibe los bytes ya en memoria —así lo llaman los ViewModels de boletines y
 * reportes—, así que hay que escribirlos a `NSTemporaryDirectory()` antes de compartirlos: el
 * `UIActivityViewController` comparte URLs, no datos sueltos, si se quiere que la hoja ofrezca
 * "Guardar en Archivos".
 *
 * [abrirUrl] la usa además la videoconferencia (una URL de 8x8.vc con el JWT dentro) y el aviso de
 * versión mínima, que debe llevar al App Store y no a Play.
 */
class VisorArchivosIos : VisorArchivos {

    override suspend fun abrirDescarga(bytes: ByteArray, nombre: String, mimeType: String) =
        TODO("Fase 6: escribir a NSTemporaryDirectory() y presentar UIActivityViewController")

    override fun abrirUrl(url: String) =
        TODO("Fase 6: UIApplication.sharedApplication.openURL(NSURL(string = url))")
}
