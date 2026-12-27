package com.calmread.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.calmread.app.domain.model.ReaderThemeMode

@Immutable
data class CalmReadExtras(
    val hairline: Color,
    val accentSoft: Color,
    val isEInk: Boolean,
    val isDark: Boolean,
    val translationBorder: Color,
    val translationBg: Color
)

val LocalCalmReadExtras = staticCompositionLocalOf {
    CalmReadExtras(
        hairline = PaperHairline,
        accentSoft = PaperAccentSoft,
        isEInk = false,
        isDark = false,
        translationBorder = PaperAccent,
        translationBg = PaperAccentSoft.copy(alpha = 0.55f)
    )
}

private val LightScheme = lightColorScheme(
    primary = PaperAccent,
    onPrimary = Color.White,
    primaryContainer = PaperAccentSoft,
    onPrimaryContainer = PaperInk,
    secondary = PaperAccent,
    onSecondary = Color.White,
    secondaryContainer = PaperAccentSoft,
    onSecondaryContainer = PaperAccent,
    background = PaperBackground,
    onBackground = PaperInk,
    surface = PaperSurface,
    onSurface = PaperInk,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = PaperInkMuted,
    outline = PaperHairline,
    outlineVariant = PaperHairline
)

private val SepiaScheme = lightColorScheme(
    primary = SepiaAccent,
    onPrimary = Color.White,
    primaryContainer = SepiaAccentSoft,
    onPrimaryContainer = SepiaInk,
    secondary = SepiaAccent,
    onSecondary = Color.White,
    secondaryContainer = SepiaAccentSoft,
    onSecondaryContainer = SepiaAccent,
    background = SepiaBackground,
    onBackground = SepiaInk,
    surface = SepiaSurface,
    onSurface = SepiaInk,
    surfaceVariant = SepiaSurfaceVariant,
    onSurfaceVariant = SepiaInkMuted,
    outline = SepiaHairline,
    outlineVariant = SepiaHairline
)

private val DarkScheme = darkColorScheme(
    primary = NightAccent,
    onPrimary = Color(0xFF0B1613),
    primaryContainer = NightAccentSoft,
    onPrimaryContainer = NightAccent,
    secondary = NightAccent,
    onSecondary = Color(0xFF0B1613),
    secondaryContainer = NightAccentSoft,
    onSecondaryContainer = NightInk,
    background = NightBackground,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightInkMuted,
    outline = Color(0xFF3E4650),
    outlineVariant = NightHairline
)

private val EInkScheme = lightColorScheme(
    primary = EInkAccent,
    onPrimary = Color.White,
    primaryContainer = EInkAccentSoft,
    onPrimaryContainer = EInkInk,
    secondary = EInkAccent,
    onSecondary = Color.White,
    secondaryContainer = EInkAccentSoft,
    onSecondaryContainer = EInkInk,
    background = EInkBackground,
    onBackground = EInkInk,
    surface = EInkSurface,
    onSurface = EInkInk,
    surfaceVariant = EInkSurfaceVariant,
    onSurfaceVariant = EInkInkMuted,
    outline = EInkHairline,
    outlineVariant = EInkHairline
)

/**
 * Refined, high-contrast switch color grading across Paper, Sepia, Night, and E-Ink.
 * Fixes murky unchecked switches & harsh thumbs in Night mode.
 */
@Composable
fun calmSwitchColors(): SwitchColors {
    val extras = LocalCalmReadExtras.current
    return when {
        extras.isEInk -> SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Color.Black,
            checkedBorderColor = Color.Black,
            uncheckedThumbColor = Color.Black,
            uncheckedTrackColor = Color.White,
            uncheckedBorderColor = Color.Black
        )
        extras.isDark -> SwitchDefaults.colors(
            checkedThumbColor = Color(0xFF0B1613),
            checkedTrackColor = NightAccent,
            checkedBorderColor = NightAccent,
            uncheckedThumbColor = Color(0xFFB4BDC6),
            uncheckedTrackColor = Color(0xFF283038),
            uncheckedBorderColor = Color(0xFF56606B)
        )
        MaterialTheme.colorScheme.background == SepiaBackground -> SwitchDefaults.colors(
            checkedThumbColor = Color(0xFFFAF3E6),
            checkedTrackColor = SepiaAccent,
            checkedBorderColor = SepiaAccent,
            uncheckedThumbColor = Color(0xFFFAF3E6),
            uncheckedTrackColor = Color(0xFFDFD2BC),
            uncheckedBorderColor = Color(0xFF9C8B75)
        )
        else -> SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = PaperAccent,
            checkedBorderColor = PaperAccent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color(0xFFE7E2D9),
            uncheckedBorderColor = Color(0xFFA29B90)
        )
    }
}

@Composable
fun CalmReadTheme(
    themeMode: ReaderThemeMode = ReaderThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveMode = when (themeMode) {
        ReaderThemeMode.SYSTEM -> if (systemDark) ReaderThemeMode.DARK else ReaderThemeMode.LIGHT
        else -> themeMode
    }

    val colorScheme = when (effectiveMode) {
        ReaderThemeMode.LIGHT -> LightScheme
        ReaderThemeMode.SEPIA -> SepiaScheme
        ReaderThemeMode.DARK -> DarkScheme
        ReaderThemeMode.E_INK -> EInkScheme
        ReaderThemeMode.SYSTEM -> LightScheme
    }

    val extras = when (effectiveMode) {
        ReaderThemeMode.LIGHT -> CalmReadExtras(
            hairline = PaperHairline,
            accentSoft = PaperAccentSoft,
            isEInk = false,
            isDark = false,
            translationBorder = PaperAccent,
            translationBg = PaperAccentSoft.copy(alpha = 0.55f)
        )
        ReaderThemeMode.SEPIA -> CalmReadExtras(
            hairline = SepiaHairline,
            accentSoft = SepiaAccentSoft,
            isEInk = false,
            isDark = false,
            translationBorder = SepiaAccent,
            translationBg = SepiaAccentSoft.copy(alpha = 0.65f)
        )
        ReaderThemeMode.DARK -> CalmReadExtras(
            hairline = NightHairline,
            accentSoft = NightAccentSoft,
            isEInk = false,
            isDark = true,
            translationBorder = NightAccent,
            translationBg = NightAccentSoft.copy(alpha = 0.7f)
        )
        ReaderThemeMode.E_INK -> CalmReadExtras(
            hairline = EInkHairline,
            accentSoft = EInkAccentSoft,
            isEInk = true,
            isDark = false,
            translationBorder = Color.Black,
            translationBg = Color(0xFFF4F4F4)
        )
        ReaderThemeMode.SYSTEM -> CalmReadExtras(
            hairline = PaperHairline,
            accentSoft = PaperAccentSoft,
            isEInk = false,
            isDark = false,
            translationBorder = PaperAccent,
            translationBg = PaperAccentSoft.copy(alpha = 0.55f)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.decorView.setBackgroundColor(colorScheme.background.toArgb())
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !extras.isDark
            controller.isAppearanceLightNavigationBars = !extras.isDark
        }
    }

    CompositionLocalProvider(LocalCalmReadExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CalmReadTypography,
            content = content
        )
    }
}
