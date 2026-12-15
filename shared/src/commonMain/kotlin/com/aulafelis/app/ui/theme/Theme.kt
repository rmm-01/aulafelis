package com.aulafelis.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily

private val Color_Outline_Subtle = AulaFelisDarkOutlineSubtle

private val AulaFelisLightColorScheme = lightColorScheme(
    primary                = AulaFelisBlue,
    onPrimary              = AulaFelisOnPrimary,
    primaryContainer       = AulaFelisLightPrimaryContainer,
    onPrimaryContainer     = AulaFelisBlueDark,

    secondary              = AulaFelisNavy,
    onSecondary            = AulaFelisOnPrimary,
    secondaryContainer     = AulaFelisLightSecondaryContainer,
    onSecondaryContainer   = AulaFelisNavy,

    tertiary               = AulaFelisYellow,
    onTertiary             = AulaFelisBackground,
    tertiaryContainer      = AulaFelisLightTertiaryContainer,
    onTertiaryContainer    = AulaFelisLightOnTertiaryContainer,

    background             = AulaFelisLightBackground,
    onBackground           = AulaFelisLightOnBackground,
    surface                = androidx.compose.ui.graphics.Color.White,
    onSurface              = AulaFelisLightOnSurface,
    surfaceVariant         = AulaFelisLightSurfaceVariant,
    onSurfaceVariant       = AulaFelisLightOnSurfaceVariant,

    error                  = AulaFelisLightError,
    onError                = AulaFelisOnPrimary,

    outline                = AulaFelisLightOutline,
    outlineVariant         = AulaFelisLightOutlineVariant,
)

private val AulaFelisDarkColorScheme = darkColorScheme(
    primary                = AulaFelisBlueLight,
    onPrimary              = AulaFelisOnPrimary,
    primaryContainer       = AulaFelisBlueContainer,
    onPrimaryContainer     = AulaFelisBlueLight,

    secondary              = AulaFelisNavyLight,
    onSecondary            = AulaFelisOnPrimary,
    secondaryContainer     = AulaFelisNavyContainer,
    onSecondaryContainer   = AulaFelisNavyLight,

    tertiary               = AulaFelisYellow,
    onTertiary             = AulaFelisBackground,
    tertiaryContainer      = AulaFelisYellowContainer,
    onTertiaryContainer    = AulaFelisYellow,

    background             = AulaFelisBackground,
    onBackground           = AulaFelisOnSurface,
    surface                = AulaFelisSurface,
    onSurface              = AulaFelisOnSurface,
    surfaceVariant         = AulaFelisSurfaceVariant,
    onSurfaceVariant       = AulaFelisOnSurfaceVariant,

    error                  = AulaFelisError,
    onError                = AulaFelisOnPrimary,

    outline                = AulaFelisSurfaceVariant,
    outlineVariant         = Color_Outline_Subtle,
)

/**
 * [fuente] la resuelve cada plataforma: en Android es Plus Jakarta Sans via Google Play Services
 * (ver `ui/theme/FuenteAulaFelis.kt` en `:app`). El valor por defecto existe para que las previews y
 * cualquier target que aun no tenga su familia rendericen con la del sistema en vez de no compilar.
 */
@Composable
fun AulaFelisTheme(
    darkTheme: Boolean = true,
    fuente: FontFamily = FontFamily.Default,
    /** Si no es nulo reemplaza la paleta de AulaFelis (Material You en Android 12+). */
    esquemaDinamico: ColorScheme? = null,
    content: @Composable () -> Unit
) {
    // `remember`: `aulafelisTypography` construye 15 `TextStyle`, y sin esto se rehacen en cada
    // recomposicion del tema — que envuelve a la app entera.
    val typography = remember(fuente) { aulafelisTypography(fuente) }
    MaterialTheme(
        colorScheme = esquemaDinamico ?: if (darkTheme) AulaFelisDarkColorScheme else AulaFelisLightColorScheme,
        typography  = typography,
        shapes      = AulaFelisShapes,
        content     = content
    )
}
