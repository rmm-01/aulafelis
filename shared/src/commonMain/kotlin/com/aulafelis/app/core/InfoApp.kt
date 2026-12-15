package com.aulafelis.app.core

/**
 * Datos de la build que la UI muestra pero la lógica no interpreta.
 *
 * Existe porque `BuildConfig` lo genera el plugin de Android en `:app` y no llega a `commonMain`.
 * En iOS lo llenará el `Info.plist`. Se inyecta como `single` para que los ViewModels que lo usan
 * sigan declarándose con `viewModelOf(::Xxx)`.
 */
data class InfoApp(
    /** Ya formateada para mostrar, p. ej. `"2.22.0 (222)"`. */
    val version: String,
    /**
     * Lo que espera `GET /api/configuracion/version-movil`: `"android"` o `"ios"`. Estaba
     * cableado como valor por defecto en `ConfiguracionApi` — con dos plataformas publicando
     * versiones distintas, el chequeo de version minima habria comparado contra la ajena.
     */
    val plataforma: String,
    /**
     * A donde mandar al usuario a actualizar cuando el backend no dice nada (`urlTienda` nulo).
     * Es nulo mientras la app no este publicada en esa tienda: entonces el dialogo de
     * actualizacion se muestra igual, pero el boton no lleva a una URL rota.
     */
    val urlTienda: String?,
    /** Material You (colores del fondo de pantalla): solo Android 12+. Decide si Settings ofrece el interruptor. */
    val colorDinamicoDisponible: Boolean = false,
)
