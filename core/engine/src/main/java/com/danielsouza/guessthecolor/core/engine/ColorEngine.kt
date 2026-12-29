package com.danielsouza.guessthecolor.core.engine

import com.danielsouza.guessthecolor.core.domain.contract.ColorAccuracyStrategy
import com.danielsouza.guessthecolor.core.domain.contract.ColorMixingStrategy
import com.danielsouza.guessthecolor.core.domain.contract.ScoringStrategy
import com.danielsouza.guessthecolor.core.domain.model.ColorRgb
import com.danielsouza.guessthecolor.core.domain.model.ColorSwatch
import com.danielsouza.guessthecolor.core.domain.model.SwatchRole
import kotlin.math.cbrt
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

class SubtractiveColorMixer : ColorMixingStrategy {

    // Cubo RYB calibrado para cores flat do Material Design
    private val c000 = intArrayOf(255, 255, 255) // Branco
    private val c100 = intArrayOf(229, 57, 53)   // Vermelho (Red 600)
    private val c010 = intArrayOf(253, 216, 53)  // Amarelo (Yellow 600)
    private val c001 = intArrayOf(30, 136, 229)  // Azul (Blue 600)
    private val c110 = intArrayOf(251, 140, 0)   // Laranja (Red + Yellow)
    private val c011 = intArrayOf(67, 160, 71)   // Verde (Yellow + Blue)
    private val c101 = intArrayOf(142, 36, 170)  // Roxo (Red + Blue)
    private val c111 = intArrayOf(93, 64, 55)    // Marrom (Red + Yellow + Blue)

    override fun mix(entries: Map<ColorSwatch, Int>): ColorRgb {
        var pRed = 0
        var pYellow = 0
        var pBlue = 0
        var pWhite = 0
        var pBlack = 0

        for ((swatch, rawPercent) in entries) {
            val pct = rawPercent.coerceIn(0, 100)
            if (pct == 0) continue
            when {
                swatch.role == SwatchRole.TINT_WHITE -> pWhite += pct
                swatch.role == SwatchRole.SHADE_BLACK -> pBlack += pct
                swatch.id == "red" -> pRed += pct
                swatch.id == "yellow" -> pYellow += pct
                swatch.id == "blue" -> pBlue += pct
            }
        }

        val chromaSum = pRed + pYellow + pBlue
        val totalSum = chromaSum + pWhite + pBlack
        if (totalSum <= 0) return ColorRgb(255, 255, 255)

        if (chromaSum == 0) {
            val whiteRatio = pWhite.toDouble() / (pWhite + pBlack)
            val gray = (33 + (255 - 33) * whiteRatio).roundToInt().coerceIn(0, 255)
            return ColorRgb(gray, gray, gray)
        }

        val maxChroma = max(pRed, max(pYellow, pBlue)).toDouble()
        val baseRgb = rybToRgb(
            r = pRed / maxChroma,
            y = pYellow / maxChroma,
            b = pBlue / maxChroma
        )

        val wChroma = chromaSum.toDouble() / totalSum
        val wWhite = pWhite.toDouble() / totalSum
        val wBlack = pBlack.toDouble() / totalSum

        return ColorRgb(
            r = (baseRgb[0] * wChroma + 255 * wWhite + 33 * wBlack).roundToInt().coerceIn(0, 255),
            g = (baseRgb[1] * wChroma + 255 * wWhite + 33 * wBlack).roundToInt().coerceIn(0, 255),
            b = (baseRgb[2] * wChroma + 255 * wWhite + 33 * wBlack).roundToInt().coerceIn(0, 255)
        )
    }

    private fun cubicInterp(t: Double): Double = t * t * (3.0 - 2.0 * t)

    private fun rybToRgb(r: Double, y: Double, b: Double): IntArray {
        val rr = cubicInterp(r.coerceIn(0.0, 1.0))
        val yy = cubicInterp(y.coerceIn(0.0, 1.0))
        val bb = cubicInterp(b.coerceIn(0.0, 1.0))
        return IntArray(3) { i ->
            val x0 = c000[i] * (1 - rr) + c100[i] * rr
            val x1 = c010[i] * (1 - rr) + c110[i] * rr
            val x2 = c001[i] * (1 - rr) + c101[i] * rr
            val x3 = c011[i] * (1 - rr) + c111[i] * rr
            val y0 = x0 * (1 - yy) + x1 * yy
            val y1 = x2 * (1 - yy) + x3 * yy
            (y0 * (1 - bb) + y1 * bb).roundToInt().coerceIn(0, 255)
        }
    }
}

class CieLabAccuracyCalculator(
    private val maxDeltaE: Double = 65.0
) : ColorAccuracyStrategy {

    override fun calculateAccuracyPercent(target: ColorRgb, actual: ColorRgb): Double {
        val lab1 = rgbToLab(target)
        val lab2 = rgbToLab(actual)
        val dL = lab1[0] - lab2[0]
        val da = lab1[1] - lab2[1]
        val db = lab1[2] - lab2[2]
        val deltaE = sqrt(dL * dL + da * da + db * db)
        val rawAccuracy = ((1.0 - deltaE / maxDeltaE) * 100.0).coerceIn(0.0, 100.0)
        return (rawAccuracy * 10.0).roundToInt() / 10.0
    }

    private fun rgbToLab(c: ColorRgb): DoubleArray {
        fun linearize(channel: Int): Double {
            val s = channel / 255.0
            return if (s > 0.04045) ((s + 0.055) / 1.055).pow(2.4) else s / 12.92
        }

        val sr = linearize(c.r)
        val sg = linearize(c.g)
        val sb = linearize(c.b)

        val x = (sr * 0.4124 + sg * 0.3576 + sb * 0.1805) / 0.95047
        val y = (sr * 0.2126 + sg * 0.7152 + sb * 0.0722) / 1.00000
        val z = (sr * 0.0193 + sg * 0.1192 + sb * 0.9505) / 1.08883

        fun f(t: Double): Double = if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116.0
        val fx = f(x)
        val fy = f(y)
        val fz = f(z)
        return doubleArrayOf(116.0 * fy - 16.0, 500.0 * (fx - fy), 200.0 * (fy - fz))
    }
}

class TimeFloorScoringStrategy(
    private val minTimeFactor: Double = 0.20
) : ScoringStrategy {

    override fun calculateScore(
        accuracyPercent: Double,
        remainingSeconds: Int,
        timeLimitSeconds: Int,
        maxBaseScore: Int
    ): Int {
        if (timeLimitSeconds <= 0) return 0
        val clampedRemaining = remainingSeconds.coerceIn(0, timeLimitSeconds)
        val timeRatio = clampedRemaining.toDouble() / timeLimitSeconds
        val timeFactor = minTimeFactor + (1.0 - minTimeFactor) * timeRatio
        val accuracyFactor = (accuracyPercent / 100.0).coerceIn(0.0, 1.0)
        return floor(maxBaseScore * accuracyFactor * timeFactor).toInt()
    }
}