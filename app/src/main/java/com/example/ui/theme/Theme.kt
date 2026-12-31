package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class TutorAccentColors(
    val tipContainer: Color,
    val tipBorder: Color,
    val tipContent: Color,
    val tokens: TutorThemeTokens = ThemeCatalog.defaultTheme,
    val cardRadius: Dp = 18.dp,
    val hudBorder: Color = ThemeCatalog.defaultTheme.border,
    val hudGlowPrimary: Color = ThemeCatalog.defaultTheme.accent,
    val hudGlowSecondary: Color = ThemeCatalog.defaultTheme.accentSecondary,
    val isDark: Boolean = true
)

val LocalTutorAccents = staticCompositionLocalOf {
    TutorAccentColors(
        tipContainer = SaffronTipDark,
        tipBorder = SaffronTipBorderDark,
        tipContent = SaffronTipInkDark
    )
}

private fun contrastingOnColor(bg: Color): Color {
    val lum = 0.2126f * bg.red + 0.7152f * bg.green + 0.0722f * bg.blue
    return if (lum > 0.52f) Color(0xFF0A0F1A) else Color(0xFFF8FAFC)
}

private fun buildColorScheme(tokens: TutorThemeTokens): ColorScheme {
    val surfaceLowest = compositeOver(tokens.surface, tokens.bg)
    val surfaceLow = compositeOver(
        if (tokens.isDark) tokens.surface.copy(alpha = 0.85f) else tokens.surfaceElevated.copy(alpha = 0.90f),
        tokens.bgEnd
    )
    val surfaceContainer = compositeOver(tokens.surfaceElevated, tokens.bgEnd)
    val surfaceHigh = compositeOver(
        tokens.accentSecondary.copy(alpha = if (tokens.isDark) 0.12f else 0.07f),
        surfaceContainer
    )
    val surfaceHighest = compositeOver(
        tokens.accent.copy(alpha = if (tokens.isDark) 0.16f else 0.09f),
        surfaceHigh
    )

    val primaryContainer = compositeOver(
        tokens.accentSecondary.copy(alpha = if (tokens.isDark) 0.22f else 0.14f),
        surfaceContainer
    )
    val secondaryContainer = compositeOver(
        tokens.accent.copy(alpha = if (tokens.isDark) 0.22f else 0.14f),
        surfaceContainer
    )
    val tertiaryContainer = compositeOver(
        tokens.tertiary.copy(alpha = if (tokens.isDark) 0.24f else 0.15f),
        surfaceContainer
    )

    return if (tokens.isDark) {
        darkColorScheme(
            primary = tokens.accentSecondary,
            onPrimary = contrastingOnColor(tokens.accentSecondary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = tokens.text,
            secondary = tokens.accent,
            onSecondary = contrastingOnColor(tokens.accent),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = tokens.text,
            tertiary = tokens.tertiary,
            onTertiary = contrastingOnColor(tokens.tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = tokens.text,
            background = tokens.bg,
            onBackground = tokens.text,
            surface = tokens.bg,
            onSurface = tokens.text,
            surfaceVariant = surfaceContainer,
            onSurfaceVariant = tokens.textMuted,
            surfaceContainerLowest = surfaceLowest,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            outline = tokens.border.copy(alpha = 0.55f),
            outlineVariant = tokens.border,
            error = ErrorDark,
            errorContainer = ErrorContainerDark,
            onErrorContainer = OnErrorContainerDark
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = contrastingOnColor(tokens.accent),
            primaryContainer = primaryContainer,
            onPrimaryContainer = tokens.text,
            secondary = tokens.accentSecondary,
            onSecondary = contrastingOnColor(tokens.accentSecondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = tokens.text,
            tertiary = tokens.tertiary,
            onTertiary = contrastingOnColor(tokens.tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = tokens.text,
            background = tokens.bg,
            onBackground = tokens.text,
            surface = tokens.bg,
            onSurface = tokens.text,
            surfaceVariant = surfaceContainer,
            onSurfaceVariant = tokens.textMuted,
            surfaceContainerLowest = surfaceLowest,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            outline = tokens.border.copy(alpha = 0.65f),
            outlineVariant = tokens.border,
            error = ErrorLight,
            errorContainer = ErrorContainerLight,
            onErrorContainer = OnErrorContainerLight
        )
    }
}

@Composable
fun BhashaTutorTheme(
    tokens: TutorThemeTokens = ThemeCatalog.defaultTheme,
    content: @Composable () -> Unit
) {
    val colorScheme = remember(tokens) { buildColorScheme(tokens) }
    val shapes = remember(tokens.radiusDp) {
        val r = tokens.radiusDp.dp
        Shapes(
            small = RoundedCornerShape((tokens.radiusDp * 0.55f).dp),
            medium = RoundedCornerShape(r),
            large = RoundedCornerShape((tokens.radiusDp + 4).dp),
            extraLarge = RoundedCornerShape((tokens.radiusDp + 8).dp)
        )
    }
    val accents = remember(tokens) {
        if (tokens.isDark) {
            TutorAccentColors(
                tipContainer = compositeOver(tokens.accent.copy(alpha = 0.14f), tokens.surfaceElevated),
                tipBorder = tokens.accent.copy(alpha = 0.36f),
                tipContent = Color(0xFFFFE4EF),
                tokens = tokens,
                cardRadius = tokens.radiusDp.dp,
                hudBorder = tokens.border,
                hudGlowPrimary = tokens.accent,
                hudGlowSecondary = tokens.accentSecondary,
                isDark = true
            )
        } else {
            TutorAccentColors(
                tipContainer = SaffronTipLight,
                tipBorder = SaffronTipBorderLight,
                tipContent = SaffronTipInkLight,
                tokens = tokens,
                cardRadius = tokens.radiusDp.dp,
                hudBorder = tokens.border,
                hudGlowPrimary = tokens.accent,
                hudGlowSecondary = tokens.accentSecondary,
                isDark = false
            )
        }
    }

    CompositionLocalProvider(LocalTutorAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = shapes,
            content = content
        )
    }
}
