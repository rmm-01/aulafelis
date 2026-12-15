package com.aulafelis.app.core.logging

import kotlin.concurrent.Volatile

/**
 * Fachada de logging sin dependencias de Android.
 *
 * Reemplaza a `android.util.Log` en ViewModels, repositorios e interceptors — es decir, en
 * todo el código que en la migración a Kotlin Multiplatform pasa a `commonMain`
 * (ver `.claude/context/kmp-migration.md`). La UI y las clases que ya son Android por
 * naturaleza (`MainActivity`, servicios del sistema) siguen usando `android.util.Log`.
 *
 * Se llama `Log` y expone `d`/`i`/`w`/`e` con la misma firma que la clase de Android a
 * propósito: migrar un archivo es cambiar una línea de import, no reescribir sus llamadas.
 *
 * Quién escribe de verdad lo decide [writer], que se instala una vez al arrancar la app
 * ([com.aulafelis.app.AulaFelisApp]). Por defecto **no escribe nada**, lo que hace que
 * los tests unitarios JVM funcionen sin depender de `unitTests.isReturnDefaultValues`.
 */
object Log {

    /**
     * Destino de los logs. Se asigna al arrancar la app; en tests se puede sustituir por
     * un doble para verificar que algo se registró.
     */
    @Volatile
    var writer: LogWriter = NoOpLogWriter

    fun d(tag: String, message: String, throwable: Throwable? = null) =
        writer.log(LogLevel.DEBUG, tag, message, throwable)

    fun i(tag: String, message: String, throwable: Throwable? = null) =
        writer.log(LogLevel.INFO, tag, message, throwable)

    fun w(tag: String, message: String, throwable: Throwable? = null) =
        writer.log(LogLevel.WARN, tag, message, throwable)

    fun e(tag: String, message: String, throwable: Throwable? = null) =
        writer.log(LogLevel.ERROR, tag, message, throwable)
}

enum class LogLevel { DEBUG, INFO, WARN, ERROR }

fun interface LogWriter {
    fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?)
}

/** Descarta todo. Es el valor por defecto para que los tests no necesiten configurar nada. */
object NoOpLogWriter : LogWriter {
    override fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) = Unit
}
