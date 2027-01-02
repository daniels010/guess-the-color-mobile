package com.danielsouza.guessthecolor.core.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import com.danielsouza.guessthecolor.core.domain.model.ColorRgb
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class SampledArtworkColor(
    val color: ColorRgb,
    val normX: Float,
    val normY: Float
)

/**
 * Seleciona um ponto aleatório (determinístico a partir de uma seed) dentro da pintura,
 * calcula a média de uma vizinhança 5x5 px para fidelidade visual na lupa e valida
 * luminância, saturação e homogeneidade local para evitar pretos chapados, brancos estourados
 * (incluindo cantos de tondos circulares) e bordas de alto contraste.
 */
object ArtworkColorSampler {

    fun sample(
        context: Context,
        @DrawableRes drawableRes: Int,
        seed: Long
    ): SampledArtworkColor {
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = BitmapFactory.decodeResource(context.resources, drawableRes, opts)
            ?: return SampledArtworkColor(ColorRgb(126, 154, 167), 0.5f, 0.5f)

        try {
            val w = bitmap.width
            val h = bitmap.height
            if (w < 16 || h < 16) {
                return SampledArtworkColor(ColorRgb(126, 154, 167), 0.5f, 0.5f)
            }

            val rng = Random(seed)
            var bestFallback: SampledArtworkColor? = null
            var bestFallbackScore = -1f

            // Fase 1 (tentativas 1..40): critérios rigorosos (cor rica e área limpa)
            // Fase 2 (tentativas 41..80): critérios relaxados para obras mais sóbrias/escuras
            for (attempt in 1..80) {
                val nx = 0.12f + rng.nextFloat() * 0.76f
                val ny = 0.12f + rng.nextFloat() * 0.76f
                val cx = (nx * (w - 1)).toInt().coerceIn(3, w - 4)
                val cy = (ny * (h - 1)).toInt().coerceIn(3, h - 4)

                val patch = samplePatch5x5(bitmap, cx, cy)
                val r = patch.color.r
                val g = patch.color.g
                val b = patch.color.b

                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                val sat = if (maxC == 0) 0f else (maxC - minC).toFloat() / maxC.toFloat()

                // Sempre descarta branco puro/fundo de tondo e preto absoluto
                if (luma > 0.94f || (r > 238 && g > 238 && b > 238)) continue
                if (luma < 0.06f || maxC < 22) continue

                val qualityScore = sat * 0.65f + (1f - abs(luma - 0.5f) * 1.4f).coerceIn(0f, 1f) * 0.35f -
                    (patch.avgSpread / 120f).coerceAtMost(0.5f)
                if (qualityScore > bestFallbackScore) {
                    bestFallbackScore = qualityScore
                    bestFallback = SampledArtworkColor(patch.color, nx, ny)
                }

                val strict = attempt <= 40
                val minLuma = if (strict) 0.14f else 0.09f
                val maxLuma = if (strict) 0.88f else 0.92f
                val minSat = if (strict) 0.16f else 0.07f
                val maxSpread = if (strict) 28f else 48f

                if (luma in minLuma..maxLuma && sat >= minSat && patch.avgSpread <= maxSpread) {
                    return SampledArtworkColor(patch.color, nx, ny)
                }
            }

            return bestFallback ?: SampledArtworkColor(
                color = samplePatch5x5(bitmap, w / 2, h / 2).color,
                normX = 0.5f,
                normY = 0.5f
            )
        } finally {
            bitmap.recycle()
        }
    }

    private data class PatchStats(val color: ColorRgb, val avgSpread: Float)

    private fun samplePatch5x5(bitmap: Bitmap, cx: Int, cy: Int): PatchStats {
        var sumR = 0
        var sumG = 0
        var sumB = 0
        var count = 0
        val rs = IntArray(25)
        val gs = IntArray(25)
        val bs = IntArray(25)

        for (dy in -2..2) {
            for (dx in -2..2) {
                val px = bitmap.getPixel(cx + dx, cy + dy)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                rs[count] = r
                gs[count] = g
                bs[count] = b
                sumR += r
                sumG += g
                sumB += b
                count++
            }
        }
        val avgR = (sumR / count).coerceIn(0, 255)
        val avgG = (sumG / count).coerceIn(0, 255)
        val avgB = (sumB / count).coerceIn(0, 255)

        var spreadSum = 0f
        for (i in 0 until count) {
            spreadSum += (abs(rs[i] - avgR) + abs(gs[i] - avgG) + abs(bs[i] - avgB)) / 3f
        }
        return PatchStats(
            color = ColorRgb(avgR, avgG, avgB),
            avgSpread = spreadSum / count
        )
    }
}
