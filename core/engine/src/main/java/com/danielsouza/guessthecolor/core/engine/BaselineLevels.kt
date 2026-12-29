package com.danielsouza.guessthecolor.core.engine

import com.danielsouza.guessthecolor.core.domain.contract.ColorMixingStrategy
import com.danielsouza.guessthecolor.core.domain.contract.RoundSource
import com.danielsouza.guessthecolor.core.domain.model.ColorRgb
import com.danielsouza.guessthecolor.core.domain.model.ColorSwatch
import com.danielsouza.guessthecolor.core.domain.model.GameModeConfig
import com.danielsouza.guessthecolor.core.domain.model.RoundConfig
import com.danielsouza.guessthecolor.core.domain.model.SwatchRole
import com.danielsouza.guessthecolor.core.domain.model.TargetShape

object BaselinePalette {
    val RED = ColorSwatch("red", "Vermelho", ColorRgb(229, 57, 53), SwatchRole.PRIMARY)
    val YELLOW = ColorSwatch("yellow", "Amarelo", ColorRgb(253, 216, 53), SwatchRole.PRIMARY)
    val BLUE = ColorSwatch("blue", "Azul", ColorRgb(30, 136, 229), SwatchRole.PRIMARY)
    val WHITE = ColorSwatch("white", "Branco", ColorRgb(255, 255, 255), SwatchRole.TINT_WHITE)
    val BLACK = ColorSwatch("black", "Preto", ColorRgb(33, 33, 33), SwatchRole.SHADE_BLACK)

    val classicConfig = GameModeConfig(
        modeId = "classic_baseline",
        palette = listOf(RED, YELLOW, BLUE, WHITE, BLACK),
        timeLimitSeconds = 60,
        passThresholdPercent = 70.0,
        maxBaseScore = 10_000
    )
}

class LocalBaselineRoundSource(
    private val mixer: ColorMixingStrategy
) : RoundSource {

    private data class LevelSpec(
        val number: Int,
        val title: String,
        val shape: TargetShape,
        val recipe: Map<ColorSwatch, Int>
    )

    private val specs = listOf(
        // Fases 1–5: Misturas de 2 primárias
        LevelSpec(1, "Laranja Solar", TargetShape.SQUIRCLE, mapOf(BaselinePalette.RED to 50, BaselinePalette.YELLOW to 50)),
        LevelSpec(2, "Verde Folha", TargetShape.CIRCLE, mapOf(BaselinePalette.YELLOW to 50, BaselinePalette.BLUE to 50)),
        LevelSpec(3, "Roxo Violeta", TargetShape.HEXAGON, mapOf(BaselinePalette.RED to 50, BaselinePalette.BLUE to 50)),
        LevelSpec(4, "Âmbar Quente", TargetShape.DIAMOND, mapOf(BaselinePalette.RED to 30, BaselinePalette.YELLOW to 70)),
        LevelSpec(5, "Verde Limão", TargetShape.SQUIRCLE, mapOf(BaselinePalette.YELLOW to 75, BaselinePalette.BLUE to 25)),

        // Fases 6–10: Primárias + Branco/Preto (luminosidade)
        LevelSpec(6, "Azul Céu", TargetShape.CIRCLE, mapOf(BaselinePalette.BLUE to 55, BaselinePalette.WHITE to 45)),
        LevelSpec(7, "Rosa Pastel", TargetShape.SQUIRCLE, mapOf(BaselinePalette.RED to 45, BaselinePalette.WHITE to 55)),
        LevelSpec(8, "Azul Marinho", TargetShape.HEXAGON, mapOf(BaselinePalette.BLUE to 55, BaselinePalette.BLACK to 45)),
        LevelSpec(9, "Vermelho Vinho", TargetShape.DIAMOND, mapOf(BaselinePalette.RED to 60, BaselinePalette.BLACK to 40)),
        LevelSpec(10, "Cinza Grafite", TargetShape.CIRCLE, mapOf(BaselinePalette.WHITE to 45, BaselinePalette.BLACK to 55)),

        // Fases 11–15: Receitas compostas (3 a 4 cores)
        LevelSpec(11, "Verde Menta", TargetShape.SQUIRCLE, mapOf(BaselinePalette.YELLOW to 35, BaselinePalette.BLUE to 35, BaselinePalette.WHITE to 30)),
        LevelSpec(12, "Lilás Suave", TargetShape.CIRCLE, mapOf(BaselinePalette.RED to 30, BaselinePalette.BLUE to 30, BaselinePalette.WHITE to 40)),
        LevelSpec(13, "Verde Musgo", TargetShape.HEXAGON, mapOf(BaselinePalette.YELLOW to 35, BaselinePalette.BLUE to 35, BaselinePalette.BLACK to 30)),
        LevelSpec(14, "Pêssego Claro", TargetShape.DIAMOND, mapOf(BaselinePalette.RED to 30, BaselinePalette.YELLOW to 30, BaselinePalette.WHITE to 40)),
        LevelSpec(15, "Terracota", TargetShape.SQUIRCLE, mapOf(BaselinePalette.RED to 45, BaselinePalette.YELLOW to 30, BaselinePalette.WHITE to 15, BaselinePalette.BLACK to 10))
    )

    private val rounds: List<RoundConfig> by lazy {
        specs.map { spec ->
            RoundConfig(
                roundId = "classic_${spec.number}",
                levelNumber = spec.number,
                title = spec.title,
                shape = spec.shape,
                targetColor = mixer.mix(spec.recipe),
                modeConfig = BaselinePalette.classicConfig
            )
        }
    }

    override suspend fun getRound(levelNumber: Int): RoundConfig? =
        rounds.firstOrNull { it.levelNumber == levelNumber }

    override suspend fun getTotalRounds(): Int = rounds.size
}