package com.danielsouza.guessthecolor.core.domain.model

data class ColorRgb(
    val r: Int,
    val g: Int,
    val b: Int
) {
    init {
        require(r in 0..255 && g in 0..255 && b in 0..255) {
            "RGB values must be in 0..255, got ($r, $g, $b)"
        }
    }
}

enum class SwatchRole {
    PRIMARY,
    TINT_WHITE,
    SHADE_BLACK,
    EXTENDED
}

data class ColorSwatch(
    val id: String,
    val name: String,
    val color: ColorRgb,
    val role: SwatchRole
)

enum class TargetShape {
    SQUIRCLE,
    CIRCLE,
    HEXAGON,
    DIAMOND
}

data class GameModeConfig(
    val modeId: String,
    val palette: List<ColorSwatch>,
    val timeLimitSeconds: Int = 60,
    val passThresholdPercent: Double = 70.0,
    val maxBaseScore: Int = 10_000
)

data class RoundConfig(
    val roundId: String,
    val levelNumber: Int,
    val title: String,
    val shape: TargetShape,
    val targetColor: ColorRgb,
    val modeConfig: GameModeConfig
)

data class MixResult(
    val mixedColor: ColorRgb,
    val accuracyPercent: Double,
    val passed: Boolean,
    val score: Int,
    val remainingSeconds: Int
)

data class MatchScoreRecord(
    val id: Long = 0L,
    val modeId: String,
    val levelNumber: Int,
    val accuracyPercent: Double,
    val remainingSeconds: Int,
    val score: Int,
    val playedAtEpochMillis: Long
)