package com.aulafelis.app.core.logging

import android.util.Log as AndroidLog

/**
 * Escribe en Logcat. Es la única pieza del logging atada a Android: en la migración a KMP
 * este archivo pasa a `androidMain` y su equivalente iOS (`NSLog`/`os_log`) a `iosMain`,
 * sin que cambie ningún call site.
 */
object AndroidLogWriter : LogWriter {
    override fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) {
        when (level) {
            LogLevel.DEBUG -> AndroidLog.d(tag, message, throwable)
            LogLevel.INFO -> AndroidLog.i(tag, message, throwable)
            LogLevel.WARN -> AndroidLog.w(tag, message, throwable)
            LogLevel.ERROR -> AndroidLog.e(tag, message, throwable)
        }
    }
}
