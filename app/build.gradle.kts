// Importado y no escrito como `java.util.Properties`: en el DSL de Kotlin, `java` es la extension
// del proyecto y tapa el nombre del paquete, asi que la ruta completa no resuelve.
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

/**
 * URL base de la API configurable por propiedad Gradle:
 *   ./gradlew assembleDebug -PAULAFELIS_API_URL=https://mi-backend.example/
 * Por defecto apunta al host del emulador Android (10.0.2.2:5090).
 */
val apiUrl = providers.gradleProperty("AULAFELIS_API_URL")
    .orElse("http://10.0.2.2:5090/")
    .get()
    .let { if (it.endsWith("/")) it else "$it/" }

/** Activa el backend simulado en memoria: ./gradlew assembleDebug -PAULAFELIS_DEMO=true */
val modoDemo = providers.gradleProperty("AULAFELIS_DEMO")
    .map { it.equals("true", ignoreCase = true) }
    .getOrElse(false)

/** Credenciales de firma opcionales para release (keystore.properties está ignorado por git). */
val propiedadesFirma = rootProject.file("keystore.properties")
    .takeIf { it.exists() }
    ?.let { archivo -> Properties().apply { archivo.inputStream().use(::load) } }

android {
    namespace = "com.aulafelis.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.aulafelis.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "BASE_URL", "\"$apiUrl\"")
        buildConfigField("boolean", "DEMO", modoDemo.toString())
    }

    signingConfigs {
        propiedadesFirma?.let { credenciales ->
            create("release") {
                storeFile = rootProject.file(credenciales.getProperty("storeFile"))
                storePassword = credenciales.getProperty("storePassword")
                keyAlias = credenciales.getProperty("keyAlias")
                keyPassword = credenciales.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "BASE_URL", "\"$apiUrl\"")
            buildConfigField("boolean", "DEMO", modoDemo.toString())
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            buildConfigField("String", "BASE_URL", "\"$apiUrl\"")
            buildConfigField("boolean", "DEMO", modoDemo.toString())
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        optIn.add("kotlinx.serialization.ExperimentalSerializationApi")
        optIn.add("androidx.compose.ui.ExperimentalComposeUiApi")
    }
}

dependencies {
    implementation(project(":shared"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.splashscreen)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.mock)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.json)
    implementation(libs.ktor.client.logging)
    implementation(libs.ktor.client.auth)

    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.room.runtime)
    implementation(libs.androidx.sqlite.framework)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.koin.bom))
    testImplementation(libs.koin.test)
    testImplementation(libs.koin.test.junit4)
    testImplementation(kotlin("reflect"))
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
