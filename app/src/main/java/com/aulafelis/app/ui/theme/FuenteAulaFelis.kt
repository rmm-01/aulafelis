package com.aulafelis.app.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.aulafelis.app.R

/**
 * La cara Android de la fuente que pide [AulaFelisTheme].
 *
 * Se queda en `:app` porque los cuatro `R.font.plus_jakarta_sans_*` no son ficheros: son
 * *downloadable fonts* que descarga y cachea Google Play Services. Eso ahorra ~400 KB de APK y no
 * tiene equivalente en iOS, donde habra que empaquetar los `.ttf` en `composeResources/` y armar
 * otra `FontFamily` con el mismo nombre de rol.
 */
val AulaFelisFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
)
