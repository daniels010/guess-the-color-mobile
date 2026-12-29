package com.danielsouza.guessthecolor.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.danielsouza.guessthecolor.R

val FrauncesFont = FontFamily(
    Font(R.font.fraunces_semibold, FontWeight.Normal),
    Font(R.font.fraunces_semibold, FontWeight.Medium),
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
    Font(R.font.fraunces_bold, FontWeight.Bold),
    Font(R.font.fraunces_bold, FontWeight.ExtraBold),
    Font(R.font.fraunces_bold, FontWeight.Black)
)

val BricolageFont = FontFamily(
    Font(R.font.bricolage_regular, FontWeight.Normal),
    Font(R.font.bricolage_medium, FontWeight.Medium),
    Font(R.font.bricolage_semibold, FontWeight.SemiBold),
    Font(R.font.bricolage_bold, FontWeight.Bold),
    Font(R.font.bricolage_bold, FontWeight.ExtraBold),
    Font(R.font.bricolage_bold, FontWeight.Black)
)

private val DefaultTypography = Typography()

val GameTypography = Typography(
    // Títulos e destaques -> Fraunces
    displayLarge = DefaultTypography.displayLarge.copy(fontFamily = FrauncesFont),
    displayMedium = DefaultTypography.displayMedium.copy(fontFamily = FrauncesFont),
    displaySmall = DefaultTypography.displaySmall.copy(fontFamily = FrauncesFont),
    headlineLarge = DefaultTypography.headlineLarge.copy(fontFamily = FrauncesFont),
    headlineMedium = DefaultTypography.headlineMedium.copy(fontFamily = FrauncesFont),
    headlineSmall = DefaultTypography.headlineSmall.copy(fontFamily = FrauncesFont),
    titleLarge = DefaultTypography.titleLarge.copy(fontFamily = FrauncesFont),

    // Interface, botões e corpo -> Bricolage Grotesque
    titleMedium = DefaultTypography.titleMedium.copy(fontFamily = BricolageFont),
    titleSmall = DefaultTypography.titleSmall.copy(fontFamily = BricolageFont),
    bodyLarge = DefaultTypography.bodyLarge.copy(fontFamily = BricolageFont),
    bodyMedium = DefaultTypography.bodyMedium.copy(fontFamily = BricolageFont),
    bodySmall = DefaultTypography.bodySmall.copy(fontFamily = BricolageFont),
    labelLarge = DefaultTypography.labelLarge.copy(fontFamily = BricolageFont),
    labelMedium = DefaultTypography.labelMedium.copy(fontFamily = BricolageFont),
    labelSmall = DefaultTypography.labelSmall.copy(fontFamily = BricolageFont)
)