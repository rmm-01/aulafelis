package com.aulafelis.app.core.di.koin

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.lifecycle.SavedStateHandle
import com.aulafelis.app.core.storage.AlmacenClaveValor
import io.ktor.client.engine.HttpClientEngine
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.verify

/**
 * Sustituye a lo que Hilt hacía gratis: **validar el grafo de dependencias sin arrancar la app**.
 *
 * El cambio de Hilt a Koin mueve el fallo de sitio. Hilt genera el cableado con KSP, así que una
 * dependencia sin proveedor no compila. Koin resuelve en runtime: el mismo error aparecería al
 * abrir la pantalla que la necesita, en el dispositivo, en producción. Este test lo devuelve al
 * momento de compilar la suite.
 *
 * Se usa `verify()` y no `checkModules()` a propósito: `checkModules` **ejecuta** cada lambda de
 * definición, lo que aquí significaría construir de verdad `TokenStorage` (que abre
 * `EncryptedSharedPreferences`) contra un `Context` falso. `verify()` solo mira por reflexión los
 * constructores de los tipos declarados, que es exactamente la comprobación que se perdió.
 *
 * `extraTypes` son los tipos que en runtime **sí** existen pero que ningún módulo declara: los
 * aporta `startKoin` (`androidContext()`) o son parámetros de una lambda.
 */
@OptIn(KoinExperimentalAPI::class)
class ModulosKoinTest {

    private val tiposDeEntorno = listOf(
        Context::class,           // lo inyecta androidContext() en startKoin
        HttpClientEngine::class,  // ver nota abajo
        SavedStateHandle::class,  // lo aportan los CreationExtras del dueño del ViewModel
        DataStore::class,         // lo fabrica crearPreferencias() dentro de la lambda
        AlmacenClaveValor::class, // idem, AlmacenSharedPreferences(...) dentro de la lambda
    )

    /*
     * Sobre `HttpClientEngine`: `verify` no mira dentro de la lambda de definición, mira el
     * constructor del tipo declarado. Para `HttpClient` eso es `HttpClient(engine, block)`, y
     * concluye que falta un proveedor de `HttpClientEngine` — pero el engine no sale del grafo,
     * lo fabrica `crearEngineOkHttp` dentro de la propia lambda.
     *
     * Es el límite de la herramienta: comprueba la *forma* de los constructores, no ejecuta nada.
     * Vale la pena saberlo porque marca hasta dónde llega esta red de seguridad: coge una
     * dependencia sin proveedor, no un `get()` con el qualifier equivocado.
     *
     * `SavedStateHandle` es el mismo caso por otra vía: lo usan `ProfesorCursoViewModel`,
     * `MensajeriaViewModel` y `ProfesorSalonViewModel`, y Koin lo saca de los `CreationExtras` del
     * propietario del ViewModel, no del grafo. Que esté aquí significa que **esas tres pantallas
     * necesitan comprobación en dispositivo** cuando se mueva el interruptor: es lo único del
     * cableado de ViewModels que este test no puede cubrir.
     *
     * `DataStore` y `AlmacenClaveValor` son otra vez el caso del engine, y por partida doble: son
     * los almacenes de disco de `ThemePreference`, `OnboardingPreference`, `ViewAsSessionHolder`,
     * `TokenStorage` y `PermisosStorage`. Ninguno sale de un `get()` — los fabrican
     * `crearPreferencias(...)` y `AlmacenSharedPreferences(...)` dentro de cada lambda.
     *
     * Tampoco podrían salir del grafo tal cual: cada grupo es **un mismo tipo apuntando a archivos
     * distintos**, así que declararlos sin qualifier los haría colisionar. El precio de tenerlos
     * aquí es concreto y conviene saberlo: este test ya no detecta que un `single` reciba el archivo
     * equivocado. Esa parte la sostienen los nombres literales en `ModulosKoin` y el KDoc de
     * `crearPreferencias` sobre no cambiar la ruta.
     */

    /**
     * Se verifica la raíz, no los módulos por separado: el grafo los cruza (`moduloRed`
     * pide `TokenStorage`, que declara `moduloNucleo`), y `verify` sobre una lista comprueba cada
     * módulo aislado. `moduloAulaFelis` los agrupa con `includes()`, que es lo que `verify` sigue.
     */
    @Test
    fun `el grafo completo no tiene dependencias sin proveedor`() {
        moduloAulaFelis.verify(extraTypes = tiposDeEntorno)
    }
}
