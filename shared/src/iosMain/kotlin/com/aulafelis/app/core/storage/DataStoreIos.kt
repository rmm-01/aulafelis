package com.aulafelis.app.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

/**
 * Crea el `DataStore` de preferencias de iOS. Gemelo de `crearPreferencias(context, nombre)`.
 *
 * Lo consumen `ThemePreference`, `OnboardingPreference` y `ViewAsSessionHolder`, que están en
 * `commonMain` y reciben el `DataStore` ya construido: la parte de plataforma es solo **dónde**
 * está el archivo.
 *
 * [directorio] debe ser el de documentos de la app, el mismo que usa `crearBaseDatos`. La
 * extensión `.preferences_pb` no es decorativa — es la que DataStore espera, y con otra falla al
 * abrir.
 *
 * > Escrito desde Windows, sin compilador de Kotlin/Native delante: si `createWithPath` no
 * > resuelve, la alternativa es `PreferenceDataStoreFactory.create { … }` con un `okio.Path`.
 * > El `okio` viene de `datastore-core`, no hay que declararlo.
 */
fun crearPreferencias(directorio: String, nombre: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { "$directorio/$nombre.preferences_pb".toPath() }
    )
