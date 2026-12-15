package com.aulafelis.app.data.local

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Construye la [AulaFelisDatabase] en iOS. Gemelo de `crearBaseDatos(context)` en `:app`.
 *
 * Recibe [directorio] en vez de averiguarlo, para no arrastrar `NSFileManager` a una función que
 * de resto es idéntica a la de Android. Quien la llama debe pasar el directorio de documentos:
 *
 * ```kotlin
 * val documentos = NSFileManager.defaultManager.URLForDirectory(
 *     NSDocumentDirectory, NSUserDomainMask, appropriateForURL = null, create = false, error = null
 * )!!.path!!
 * ```
 *
 * **`NSDocumentDirectory` y no `NSCachesDirectory`**, aunque todo lo que guarda sea caché: iOS
 * puede vaciar `Caches` cuando le falta espacio, y con la base a medio borrar Room no arranca.
 * Como contrapartida hay que marcar el archivo con `isExcludedFromBackup`, o iCloud sincronizará
 * una caché reconstruible y Apple lo señala en la revisión.
 *
 * Dos diferencias con Android, y ninguna es casual:
 *
 * 1. **El driver embebe SQLite** ([BundledSQLiteDriver], ~1-2 MB). En Android se usa el del
 *    sistema porque su versión es conocida; en iOS la de `libsqlite3` varía entre versiones del SO.
 * 2. **Room no puede usar reflexión** para encontrar la implementación generada, y por eso
 *    `AulaFelisDatabase` lleva `@ConstructedBy(AulaFelisDatabaseConstructor::class)` con un `expect object`
 *    en `commonMain`. El `actual` lo genera KSP (`kspIosArm64`), no se escribe a mano: si aparece
 *    un "expect object without actual", el problema está en que KSP no corrió.
 *
 * Se mantiene `fallbackToDestructiveMigration` por lo mismo que en Android: aquí solo hay caché
 * que el backend puede volver a dar.
 */
fun crearBaseDatos(directorio: String): AulaFelisDatabase =
    Room.databaseBuilder<AulaFelisDatabase>(name = "$directorio/aulafelis_db")
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.Default)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
