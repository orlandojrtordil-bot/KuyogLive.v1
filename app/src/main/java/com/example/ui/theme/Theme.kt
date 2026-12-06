package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode {
    LIGHT, DARK, SYSTEM
}

@Immutable
data class KuyogExtendedColors(
    val isDark: Boolean,
    val stageBackground: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val accentTint: Color,
    val success: Color,
    val warning: Color,
    val demoBadgeContainer: Color,
    val demoBadgeContent: Color
)

val LocalKuyogColors = staticCompositionLocalOf {
    KuyogExtendedColors(
        isDark = false,
        stageBackground = CreamCard,
        cardBorder = LightBorder,
        subtleSurface = LightSurfaceTint,
        accentTint = EmeraldTint,
        success = SuccessGreenLight,
        warning = Color(0xFFB45309),
        demoBadgeContainer = Color(0xFFE7DFD0),
        demoBadgeContent = InkDark
    )
}

private val LightColorScheme = lightColorScheme(
    primary = Emerald,
    onPrimary = Ivory,
    primaryContainer = EmeraldTint,
    onPrimaryContainer = Emerald,
    secondary = InkMutedLight,
    onSecondary = Ivory,
    secondaryContainer = LightSurfaceTint,
    onSecondaryContainer = InkDark,
    tertiary = KuyoBowPinkBase,
    onTertiary = InkDark,
    background = Ivory,
    onBackground = InkDark,
    surface = CreamCard,
    onSurface = InkDark,
    surfaceVariant = LightSurfaceTint,
    onSurfaceVariant = InkMutedLight,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = LightError,
    onError = CreamCard
)

private val DarkColorScheme = darkColorScheme(
    primary = Sand,
    onPrimary = Obsidian,
    primaryContainer = SandTint,
    onPrimaryContainer = CreamText,
    secondary = SandMutedText,
    onSecondary = Obsidian,
    secondaryContainer = DarkSurfaceTint,
    onSecondaryContainer = CreamText,
    tertiary = YogiBlueBase,
    onTertiary = Obsidian,
    background = Obsidian,
    onBackground = CreamText,
    surface = CharcoalCard,
    onSurface = CreamText,
    surfaceVariant = DarkSurfaceTint,
    onSurfaceVariant = SandMutedText,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = DarkError,
    onError = Obsidian
)

val KuyogShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KuyogLiveTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        KuyogExtendedColors(
            isDark = true,
            stageBackground = CharcoalCard,
            cardBorder = DarkBorder,
            subtleSurface = DarkSurfaceTint,
            accentTint = SandTint,
            success = SuccessGreenDark,
            warning = Sand,
            demoBadgeContainer = SandTint,
            demoBadgeContent = CreamText
        )
    } else {
        KuyogExtendedColors(
            isDark = false,
            stageBackground = CreamCard,
            cardBorder = LightBorder,
            subtleSurface = LightSurfaceTint,
            accentTint = EmeraldTint,
            success = SuccessGreenLight,
            warning = Color(0xFF9A5B13),
            demoBadgeContainer = LightSurfaceTint,
            demoBadgeContent = InkDark
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalKuyogColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KuyogTypography,
            shapes = KuyogShapes,
            content = content
        )
    }
}
