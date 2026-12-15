package com.aulafelis.app

import android.app.Application
import com.aulafelis.app.core.di.koin.moduloAulaFelis
import com.aulafelis.app.core.logging.AndroidLogWriter
import com.aulafelis.app.core.logging.Log
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class AulaFelisApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // La fachada de logging no escribe nada hasta que se le instala un writer.
        Log.writer = AndroidLogWriter

        // Donde antes bastaba `@HiltAndroidApp`. Hilt generaba el componente en compilación; Koin
        // construye el contenedor aquí, así que el arranque es el único momento en que puede
        // fallar el grafo entero. `ModulosKoinTest` lo verifica antes de llegar a este punto.
        startKoin {
            if (BuildConfig.DEBUG) androidLogger(Level.ERROR)
            androidContext(this@AulaFelisApp)
            modules(moduloAulaFelis)
        }
    }
}
