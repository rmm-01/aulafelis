package com.aulafelis.app.core.logging

/**
 * Escribe con `println`, que en Kotlin/Native va a la consola de Xcode.
 *
 * Es el gemelo de `AndroidLogWriter` y, a diferencia del resto del andamiaje, **está terminado**:
 * `println` basta para desarrollar. Si más adelante hace falta filtrar por subsistema en Console
 * .app, se cambia por `os_log` sin tocar ni un call site — de eso trata la fachada `Log`.
 *
 * Se instala una vez al arrancar, igual que hace `AulaFelisApp` en Android:
 * `Log.writer = IosLogWriter`.
 */
object IosLogWriter : LogWriter {
    override fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) {
        val letra = when (level) {
            LogLevel.DEBUG -> "D"
            LogLevel.INFO -> "I"
            LogLevel.WARN -> "W"
            LogLevel.ERROR -> "E"
        }
        println("$letra/$tag: $message")
        throwable?.let { println("$letra/$tag: ${it.stackTraceToString()}") }
    }
}
