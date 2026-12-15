package com.aulafelis.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Construye la [AulaFelisDatabase] en Android. El equivalente de iOS creará la misma base sobre el
 * driver bundled y una ruta de `NSDocumentDirectory`.
 *
 * Tres cosas cambian respecto al `Room.databaseBuilder(context, Clase::class.java, "nombre")` de
 * antes, y las tres son consecuencia de que Room 2.7 sea multiplataforma:
 *
 * 1. **La base se identifica por ruta, no por nombre.** `getDatabasePath` devuelve exactamente la
 *    que usaba el nombre `"aulafelis_db"`, así que la caché offline de quien ya tiene la app instalada
 *    sigue donde estaba.
 * 2. **El driver es explícito.** [AndroidSQLiteDriver] usa el SQLite que ya trae el sistema: no
 *    suma nada al tamaño del APK. `BundledSQLiteDriver` embebe el motor (~1-2 MB por ABI) y es el
 *    que hará falta en iOS, pero no hay razón para pagarlo aquí.
 * 3. **El contexto de las consultas es explícito.** Room ya no gestiona su propio pool de hilos.
 *
 * Se mantiene `fallbackToDestructiveMigration`: todo lo que hay aquí es caché de datos que el
 * backend puede volver a dar, así que perderla en un cambio de esquema es preferible a escribir
 * migraciones.
 */
fun crearBaseDatos(context: Context): AulaFelisDatabase =
    Room.databaseBuilder<AulaFelisDatabase>(
        context = context,
        name = context.getDatabasePath("aulafelis_db").absolutePath,
    )
        .setDriver(AndroidSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
