package com.aulanova.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily

private val Color_Outline_Subtle = AulaNovaDarkOutlineSubtle

private val AulaNovaLightColorScheme = lightColorScheme(
    primary                = AulaNovaGreen,
    onPrimary              = AulaNovaOnPrimary,
    primaryContainer       = AulaNovaLightPrimaryContainer,
    onPrimaryContainer     = AulaNovaGreenDark,

    secondary              = AulaNovaNavy,
    onSecondary            = AulaNovaOnPrimary,
    secondaryContainer     = AulaNovaLightSecondaryContainer,
    onSecondaryContainer   = AulaNovaNavy,

    tertiary               = AulaNovaYellow,
    onTertiary             = AulaNovaBackground,
    tertiaryContainer      = AulaNovaLightTertiaryContainer,
    onTertiaryContainer    = AulaNovaLightOnTertiaryContainer,

    background             = AulaNovaLightBackground,
    onBackground           = AulaNovaLightOnBackground,
    surface                = androidx.compose.ui.graphics.Color.White,
    onSurface              = AulaNovaLightOnSurface,
    surfaceVariant         = AulaNovaLightSurfaceVariant,
    onSurfaceVariant       = AulaNovaLightOnSurfaceVariant,

    error                  = AulaNovaLightError,
    onError                = AulaNovaOnPrimary,

    outline                = AulaNovaLightOutline,
    outlineVariant         = AulaNovaLightOutlineVariant,
)

private val AulaNovaDarkColorScheme = darkColorScheme(
    primary                = AulaNovaGreenLight,
    onPrimary              = AulaNovaOnPrimary,
    primaryContainer       = AulaNovaGreenContainer,
    onPrimaryContainer     = AulaNovaGreenLight,

    secondary              = AulaNovaNavyLight,
    onSecondary            = AulaNovaOnPrimary,
    secondaryContainer     = AulaNovaNavyContainer,
    onSecondaryContainer   = AulaNovaNavyLight,

    tertiary               = AulaNovaYellow,
    onTertiary             = AulaNovaBackground,
    tertiaryContainer      = AulaNovaYellowContainer,
    onTertiaryContainer    = AulaNovaYellow,

    background             = AulaNovaBackground,
    onBackground           = AulaNovaOnSurface,
    surface                = AulaNovaSurface,
    onSurface              = AulaNovaOnSurface,
    surfaceVariant         = AulaNovaSurfaceVariant,
    onSurfaceVariant       = AulaNovaOnSurfaceVariant,

    error                  = AulaNovaError,
    onError                = AulaNovaOnPrimary,

    outline                = AulaNovaSurfaceVariant,
    outlineVariant         = Color_Outline_Subtle,
)

/**
 * [fuente] la resuelve cada plataforma: en Android es Plus Jakarta Sans via Google Play Services
 * (ver `ui/theme/FuenteAulaNova.kt` en `:app`). El valor por defecto existe para que las previews y
 * cualquier target que aun no tenga su familia rendericen con la del sistema en vez de no compilar.
 */
@Composable
fun AulaNovaTheme(
    darkTheme: Boolean = true,
    fuente: FontFamily = FontFamily.Default,
    /** Si no es nulo reemplaza la paleta de AulaNova (Material You en Android 12+). */
    esquemaDinamico: ColorScheme? = null,
    content: @Composable () -> Unit
) {
    // `remember`: `aulanovaTypography` construye 15 `TextStyle`, y sin esto se rehacen en cada
    // recomposicion del tema — que envuelve a la app entera.
    val typography = remember(fuente) { aulanovaTypography(fuente) }
    MaterialTheme(
        colorScheme = esquemaDinamico ?: if (darkTheme) AulaNovaDarkColorScheme else AulaNovaLightColorScheme,
        typography  = typography,
        shapes      = AulaNovaShapes,
        content     = content
    )
}
