package com.aulafelis.app.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile

/**
 * Crea el `DataStore` de preferencias que consumen las clases de `commonMain`
 * (`ThemePreference`, `OnboardingPreference`, `ViewAsSessionHolder`).
 *
 * Sustituye al delegado `Context.preferencesDataStore`, que es lo único de DataStore atado a
 * Android. **La ruta es deliberadamente la misma que producía el delegado**
 * (`filesDir/datastore/<nombre>.preferences_pb`, vía [preferencesDataStoreFile]): cambiarla dejaría
 * huérfanos los archivos de los usuarios que ya tienen la app instalada, que volverían a ver el
 * onboarding y perderían su preferencia de tema.
 *
 * Un archivo solo admite un `DataStore` vivo por proceso, así que cada [nombre] debe usarse en un
 * único `single` del grafo de Koin.
 */
fun crearPreferencias(context: Context, nombre: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile(nombre) }
    )
