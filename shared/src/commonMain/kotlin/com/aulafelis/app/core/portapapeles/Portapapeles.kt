package com.aulafelis.app.core.portapapeles

/**
 * Copiar texto al portapapeles del sistema.
 *
 * Compose Multiplatform expone `LocalClipboard`, pero el tipo que consume —`ClipEntry`— es
 * `expect` y en la 1.11 no tiene fabrica en `commonMain`: para construirlo hay que nombrar
 * `android.content.ClipData`. Antes que dejar un `expect fun` sin `actual` de iOS (deuda que no
 * fallaria hasta compilar en un Mac), se desacopla como el resto: interfaz aqui, implementacion
 * por plataforma, resuelta por Koin.
 */
interface Portapapeles {
    fun copiar(texto: String)
}
