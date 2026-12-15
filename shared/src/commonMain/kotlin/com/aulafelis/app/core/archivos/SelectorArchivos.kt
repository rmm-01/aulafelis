package com.aulafelis.app.core.archivos

import androidx.compose.runtime.staticCompositionLocalOf

/** Lo que devuelve el selector: la referencia opaca y un nombre para mostrar. */
data class ArchivoElegido(val ref: ArchivoRef, val nombre: String)

/**
 * Pedirle al usuario un archivo: del disco o de la camara.
 *
 * Es el complemento de [LectorArchivos] del lado de la UI. Aquel resuelve *como se lee* un
 * [ArchivoRef] y lo inyecta Koin en los ViewModels; este resuelve *como se obtiene*, y no puede
 * ir por Koin: en Android el selector es un `ActivityResultLauncher`, que hay que registrar
 * durante la composicion y no en un contenedor. De ahi el [LocalSelectorArchivos].
 *
 * Los callbacks se invocan **solo si hubo archivo**. Cancelar el selector, o denegar el permiso
 * de camara, no llama a nada — las pantallas no distinguen esos casos.
 */
interface SelectorArchivos {

    /**
     * [mimeType] filtra lo que ofrece el selector. En Android es **un solo** tipo: el
     * `GetContent` del sistema no entiende listas separadas por coma, y ante un valor que no
     * reconoce muestra todos los archivos.
     */
    fun elegirDocumento(mimeType: String = "*/*", onElegido: (ArchivoElegido) -> Unit)

    /** Pide el permiso de camara si aun no lo tiene; si el usuario lo niega, no hace nada. */
    fun tomarFoto(onTomada: (ArchivoElegido) -> Unit)
}

val LocalSelectorArchivos = staticCompositionLocalOf<SelectorArchivos> {
    error("Falta envolver la UI en ProveedorSelectorArchivos()")
}
