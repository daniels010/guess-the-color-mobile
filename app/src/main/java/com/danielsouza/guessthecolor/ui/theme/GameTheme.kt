package com.danielsouza.guessthecolor.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class GameColorTokens(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val primaryAction: Color,
    val onPrimaryAction: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val border: Color,
    val tubeOutline: Color,
    val tubeBackground: Color,
    val statusPillBg: Color
)

// Paleta Clara: estúdio neutro (não altera percepção das cores)
val LightGameColors = GameColorTokens(
    background = Color(0xFFF7F9FC),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF1F5F9),
    primaryAction = Color(0xFF0F172A),
    onPrimaryAction = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF94A3B8),
    border = Color(0xFFE2E8F0),
    tubeOutline = Color(0xFF2D3138),
    tubeBackground = Color(0xFFFFFFFF),
    statusPillBg = Color(0xFFE2E8F0)
)

// Paleta Escura: grafite neutro de estúdio (zero puxado azulado/roxo)
val DarkGameColors = GameColorTokens(
    background = Color(0xFF121316),
    surface = Color(0xFF1C1E24),
    surfaceVariant = Color(0xFF262932),
    primaryAction = Color(0xFFF4F6FA),
    onPrimaryAction = Color(0xFF121316),
    textPrimary = Color(0xFFF4F6FA),
    textSecondary = Color(0xFFB4BAC8),
    textMuted = Color(0xFF7B8294),
    border = Color(0xFF2E323E),
    tubeOutline = Color(0xFFDCE1EC),
    tubeBackground = Color(0xFF181A20),
    statusPillBg = Color(0xFF262932)
)

val LocalGameColors = staticCompositionLocalOf { LightGameColors }

object GameTheme {
    val colors: GameColorTokens
        @Composable get() = LocalGameColors.current
}

@Composable
fun GuessTheColorGameTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val tokens = if (darkTheme) DarkGameColors else LightGameColors
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            background = tokens.background,
            surface = tokens.surface,
            primary = tokens.primaryAction,
            onPrimary = tokens.onPrimaryAction
        )
    } else {
        lightColorScheme(
            background = tokens.background,
            surface = tokens.surface,
            primary = tokens.primaryAction,
            onPrimary = tokens.onPrimaryAction
        )
    }

    CompositionLocalProvider(LocalGameColors provides tokens) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = GameTypography,
            content = content
        )
    }
}