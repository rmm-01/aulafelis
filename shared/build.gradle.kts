plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    androidLibrary {
        namespace = "com.aulafelis.app.shared"
        compileSdk = 37
        minSdk = 26

        // En AGP, `androidResources.enable` viene en `false` por defecto para librerías KMP (a
        // diferencia de las Android normales, donde es `true`) — pensado para módulos que no
        // usan resources de Android y no quieren pagar el costo de procesarlos. Sin esto, AGP
        // nunca abre destino para assets y la tarea de Compose Multiplatform que copia
        // `composeResources/` (usados por los 48 `painterResource()`) no tiene dónde escribir:
        // el recurso queda fuera del AAR y la app crashea al pintar la primera pantalla.
        androidResources.enable = true
    }

    /*
     * Los targets de iOS, declarados en la fase 4.
     *
     * **Compilarlos requiere macOS**: Kotlin/Native no genera binarios de Apple desde Windows ni
     * Linux, y el plugin desactiva sus tareas en hosts que no lo son. Declararlos igualmente no es
     * decorativo — Gradle sigue resolviendo las dependencias de `iosMain`, y eso responde la
     * pregunta que de verdad importaba de esta fase: si las librerias de las que cuelga `:shared`
     * (Ktor, Room, DataStore, lifecycle-viewmodel, kotlinx) publican artefactos para iOS. Cuando
     * haya un Mac delante, ese frente ya estara despejado.
     *
     * `iosArm64` es el dispositivo; `iosSimulatorArm64`, el simulador en Apple Silicon. No se
     * incluye `iosX64` (simulador en Mac Intel) porque anade un target que mantener para maquinas
     * que Apple ya dejo atras.
     */
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        /*
         * El framework que importara Xcode: `import Shared` desde Swift.
         *
         * **Estatico a proposito.** Un framework dinamico habria que embeberlo y firmarlo en una
         * fase de build aparte, y el arranque paga el enlazado. Estatico entra en el binario de la
         * app y no necesita nada de eso; el coste es que hay que recompilar la app entera al
         * cambiar `:shared`, que es lo que pasa igual mientras se desarrolla.
         *
         * `baseName` es el nombre del modulo en Swift, no el del target.
         */
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    // Mismo opt-in que `:app`: los DTOs con @JsonNames viven ahora aqui.
    compilerOptions {
        optIn.add("kotlinx.serialization.ExperimentalSerializationApi")
        // Mismo motivo que en `:app`: el `BackHandler` de Compose Multiplatform es experimental.
        optIn.add("androidx.compose.ui.ExperimentalComposeUiApi")
    }

    sourceSets {
        commonMain.dependencies {
            // `api` y no `implementation`: los tipos de Ktor y de kotlinx aparecen en firmas
            // publicas de `:shared` (RespuestaApi, los DTOs), asi que `:app` tiene que verlos.
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.serialization.json)
            api(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)
            implementation(libs.ktor.client.websockets)

            // `api` porque los ViewModels que viven aqui extienden `ViewModel` y exponen
            // `StateFlow<XxxUiState>` anotado con `@Stable`: ambos tipos estan en su firma publica.
            // La version de compose-runtime esta fijada a mano a la que resuelve el BOM en `:app`
            // (1.10.4) — el BOM es una funcion de AGP y no aplica a un modulo KMP.
            api(libs.androidx.lifecycle.viewmodel)
            // `SavedStateHandle` vive aparte; lo piden los tres VM que reciben argumentos de ruta.
            api(libs.androidx.lifecycle.viewmodel.savedstate)
            // La UI multiplataforma. Se declara con el DSL `compose.*` del plugin y no con
            // coordenadas a mano a proposito: el mapa de artefactos cambio entre lineas de CMP
            // (`org.jetbrains.compose.material3` no tiene estable en la 1.11, y los iconos
            // extendidos se congelaron en 1.7.3), y el plugin sabe cual corresponde a cada una.
            // `api` porque estos tipos estan en la firma de todo composable compartido.
            api(compose.runtime)
            api(compose.foundation)
            api(compose.material3)
            api(compose.ui)
            api(compose.materialIconsExtended)
            // El generador de recursos de CMP: lee `commonMain/composeResources/` y produce el
            // objeto `Res`. Reemplaza a `R.drawable`, que solo existe en Android.
            implementation(compose.components.resources)
            // `BackHandler` multiplataforma. Va aparte porque el DSL `compose.*` no lo expone;
            // la version se toma del catalogo para no tener dos numeros que sincronizar.
            api("org.jetbrains.compose.ui:ui-backhandler:${libs.versions.composeMultiplatform.get()}")

            // La navegacion, tambien multiplataforma. `api` porque `NavHostController` esta en la
            // firma de `NavGraph`, y `MainActivity` construye el suyo con `rememberNavController()`.
            api(libs.jetbrains.navigation.compose)
            // `LifecycleResumeEffect`, para el watchdog de sesion.
            api(libs.androidx.lifecycle.runtime.compose)

            // `api` porque las pantallas que bajen aqui llaman a `koinViewModel()` en su firma
            // por defecto. El BOM de Koin lo fija `:app`; aqui hay que dar la version a mano.
            api(project.dependencies.platform(libs.koin.bom))
            api(libs.koin.compose)
            api(libs.koin.compose.viewmodel)
            api(libs.kotlinx.datetime)
            // `api` porque `DataStore<Preferences>` está en el constructor de las clases de
            // preferencias. Quien las construye (el grafo de Koin, en `:app`) necesita el tipo.
            api(libs.androidx.datastore.preferences.core)

            // `api` porque `AulaFelisDatabase` y los DAO aparecen en firmas publicas: el grafo de Koin
            // en `:app` construye la base y saca los DAO de ella.
            api(libs.room.runtime)
            api(libs.androidx.sqlite)
        }
        androidMain.dependencies {
            // Solo el engine y el TokenAuthenticator. Su gemelo de iOS sera Darwin.
            implementation(libs.ktor.client.okhttp)
            implementation(libs.okhttp)
            implementation(libs.okhttp.logging)
        }
        iosMain.dependencies {
            // El engine, sobre NSURLSession.
            implementation(libs.ktor.client.darwin)
            // El driver de Room. En Android el motor lo pone el sistema; aqui va embebido.
            implementation(libs.androidx.sqlite.bundled)
        }
    }
}

/**
 * El paquete del objeto `Res` que genera CMP. Sin esto sale de `namespace` + `.generated
 * .resources`, que aqui seria `com.aulafelis.app.shared.generated.resources` — un paquete
 * que no coincide con el resto del modulo.
 */
compose.resources {
    packageOfResClass = "com.aulafelis.app.recursos"
    publicResClass = true
}

/**
 * El compilador de Room, una vez por target. En un modulo KMP no basta `ksp(...)`: cada target
 * tiene su propia configuracion (`kspAndroid`, y manana `kspIosArm64`), porque el codigo que Room
 * genera es distinto en cada uno — en Android usa reflexion para encontrar la implementacion de la
 * base, en Native no puede y por eso hace falta `@ConstructedBy`.
 */
dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
}
