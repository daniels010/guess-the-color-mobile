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

// Paleta Clara: Ateliê de Linho & Papel de Algodão (tons quentes e neutros)
val LightGameColors = GameColorTokens(
    background = Color(0xFFF1EDE3),
    surface = Color(0xE8FAF6EE),        // Papel de algodão levemente translúcido sobre o linho
    surfaceVariant = Color(0xDCE8E1D3), // Papel linho mais denso
    primaryAction = Color(0xFF1F1D1A),  // Tinta nanquim profunda
    onPrimaryAction = Color(0xFFFAF6EE),
    textPrimary = Color(0xFF1F1D1A),
    textSecondary = Color(0xFF5C564C),
    textMuted = Color(0xFF8C8477),
    border = Color(0xFFD4CBB9),         // Traço fino de borda de papel
    tubeOutline = Color(0xFF2D2A26),
    tubeBackground = Color(0xFFFAF7F1),
    statusPillBg = Color(0xFFE5DEC9)
)

// Paleta Escura: Tela Carvão OLED & Papel Creme
val DarkGameColors = GameColorTokens(
    background = Color(0xFF0E0E10),
    surface = Color(0xDF191817),        // Carvão translúcido deixando a trama do linho aparecer
    surfaceVariant = Color(0xD9252422),
    primaryAction = Color(0xFFF2EDE2),  // Papel creme quente com alto contraste no OLED
    onPrimaryAction = Color(0xFF141312),
    textPrimary = Color(0xFFF2EDE2),
    textSecondary = Color(0xFFB3ACA0),
    textMuted = Color(0xFF7A746A),
    border = Color(0xFF33312E),         // Traço delicado de giz escuro
    tubeOutline = Color(0xFFE5DFD3),
    tubeBackground = Color(0xFF141312),
    statusPillBg = Color(0xFF252422)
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