package com.danielsouza.guessthecolor.core.engine

import com.danielsouza.guessthecolor.core.domain.model.ColorRgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorEngineTest {

    private val mixer = SubtractiveColorMixer()
    private val accuracy = CieLabAccuracyCalculator()
    private val scoring = TimeFloorScoringStrategy()

    @Test
    fun `amarelo e azul em partes iguais devem gerar verde`() {
        val result = mixer.mix(
            mapOf(
                BaselinePalette.YELLOW to 50,
                BaselinePalette.BLUE to 50
            )
        )
        // Verde Material 600 calibrado no cubo RYB: (67, 160, 71)
        assertEquals(ColorRgb(67, 160, 71), result)
    }

    @Test
    fun `adicionar branco deve clarear a cor resultante`() {
        val pureBlue = mixer.mix(mapOf(BaselinePalette.BLUE to 100))
        val lightBlue = mixer.mix(
            mapOf(
                BaselinePalette.BLUE to 50,
                BaselinePalette.WHITE to 50
            )
        )
        assertTrue(lightBlue.r > pureBlue.r && lightBlue.g > pureBlue.g)
    }

    @Test
    fun `adicionar preto deve escurecer a cor resultante`() {
        val pureRed = mixer.mix(mapOf(BaselinePalette.RED to 100))
        val darkRed = mixer.mix(
            mapOf(
                BaselinePalette.RED to 50,
                BaselinePalette.BLACK to 50
            )
        )
        assertTrue(darkRed.r < pureRed.r)
    }

    @Test
    fun `cores identicas devem retornar 100 por cento de precisao`() {
        val color = ColorRgb(251, 140, 0)
        val result = accuracy.calculateAccuracyPercent(color, color)
        assertEquals(100.0, result, 0.01)
    }

    @Test
    fun `cores muito distantes devem retornar precisao baixa`() {
        val result = accuracy.calculateAccuracyPercent(
            target = ColorRgb(255, 255, 255),
            actual = ColorRgb(0, 0, 0)
        )
        assertTrue(result < 10.0)
    }

    @Test
    fun `pontuacao com 100 por cento e tempo cheio deve dar base maxima`() {
        val pts = scoring.calculateScore(
            accuracyPercent = 100.0,
            remainingSeconds = 60,
            timeLimitSeconds = 60,
            maxBaseScore = 10_000
        )
        assertEquals(10_000, pts)
    }

    @Test
    fun `pontuacao com 0 segundos restantes deve respeitar piso minimo de 20 por cento`() {
        val pts = scoring.calculateScore(
            accuracyPercent = 100.0,
            remainingSeconds = 0,
            timeLimitSeconds = 60,
            maxBaseScore = 10_000
        )
        assertEquals(2_000, pts)
    }
}