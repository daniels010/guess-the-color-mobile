package com.danielsouza.guessthecolor.gameplay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielsouza.guessthecolor.R
import com.danielsouza.guessthecolor.core.domain.model.ColorSwatch
import com.danielsouza.guessthecolor.ui.theme.GameTheme

@Composable
internal fun AtelierHorizontalPaintTube(
    palette: List<ColorSwatch>,
    committedEntries: Map<String, Int>,
    liveDragSwatchIdProvider: () -> String?,
    liveDragFloatProvider: () -> Float,
    liveDragIntProvider: () -> Int,
    phase: GameplayPhase,
    isDarkTheme: Boolean,
    plaquePctColor: Color,
    surfacePillBg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .width(250.dp)
                .aspectRatio(640f / 257f),
            contentAlignment = Alignment.Center
        ) {
            // 1) Fundo metálico côncavo + camadas de tinta preenchendo da ESQUERDA -> DIREITA
            Canvas(modifier = Modifier.fillMaxSize()) {
                val winLeft = size.width * 0.272f
                val winTop = size.height * 0.254f
                val winW = size.width * 0.372f
                val winH = size.height * 0.492f

                val dragId = liveDragSwatchIdProvider()
                val dragPct = liveDragFloatProvider()

                var totalSum = 0f
                palette.forEach { swatch ->
                    val pct = if (dragId == swatch.id) dragPct else (committedEntries[swatch.id]?.toFloat() ?: 0f)
                    totalSum += pct
                }
                totalSum = totalSum.coerceIn(0f, 100f)

                val fillRatio = when (phase) {
                    is GameplayPhase.Mixing, is GameplayPhase.Finished -> (totalSum / 100f).coerceAtLeast(0.25f)
                    GameplayPhase.Selecting -> totalSum / 100f
                }
                val totalFillWidth = winW * fillRatio

                val backLeft = size.width * 0.262f
                val backTop = size.height * 0.236f
                val backW = size.width * 0.392f
                val backH = size.height * 0.528f
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF3E3A34),
                            0.26f to Color(0xFF645F56),
                            0.60f to Color(0xFF928D83),
                            0.86f to Color(0xFF706B62),
                            1.00f to Color(0xFF444039)
                        ),
                        startY = backTop,
                        endY = backTop + backH
                    ),
                    topLeft = Offset(backLeft, backTop),
                    size = Size(backW, backH)
                )

                clipRect(
                    left = winLeft,
                    top = winTop,
                    right = winLeft + winW,
                    bottom = winTop + winH
                ) {
                    // Sombra suave na borda superior da janela recortada
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0x4D14100A), Color.Transparent),
                            startY = winTop,
                            endY = winTop + winH * 0.24f
                        ),
                        topLeft = Offset(winLeft, winTop),
                        size = Size(winW, winH * 0.24f)
                    )

                    when (phase) {
                        is GameplayPhase.Mixing -> {
                            val mixed = phase.previewMixedColor
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.00f to mixed.shade(0.80f),
                                        0.26f to mixed.shift(18, 16, 12),
                                        0.68f to mixed.toComposeColor(),
                                        1.00f to mixed.shade(0.74f)
                                    ),
                                    startY = winTop,
                                    endY = winTop + winH
                                ),
                                topLeft = Offset(winLeft, winTop),
                                size = Size(totalFillWidth, winH)
                            )
                        }
                        is GameplayPhase.Finished -> {
                            val mixed = phase.result.mixedColor
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.00f to mixed.shade(0.80f),
                                        0.26f to mixed.shift(18, 16, 12),
                                        0.68f to mixed.toComposeColor(),
                                        1.00f to mixed.shade(0.74f)
                                    ),
                                    startY = winTop,
                                    endY = winTop + winH
                                ),
                                topLeft = Offset(winLeft, winTop),
                                size = Size(totalFillWidth, winH)
                            )
                        }
                        GameplayPhase.Selecting -> {
                            if (totalSum > 0f) {
                                var currentLeft = winLeft
                                var drawnLayers = 0
                                palette.forEach { swatch ->
                                    val pct = if (dragId == swatch.id) {
                                        dragPct
                                    } else {
                                        committedEntries[swatch.id]?.toFloat() ?: 0f
                                    }
                                    if (pct > 0.05f) {
                                        val segW = totalFillWidth * (pct / totalSum)
                                        val rightX = (currentLeft + segW).coerceAtMost(winLeft + winW)
                                        val rgb = swatch.color

                                        val paintBrush = Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0.00f to rgb.shade(0.80f),
                                                0.26f to rgb.shift(18, 16, 12),
                                                0.68f to rgb.toComposeColor(),
                                                1.00f to rgb.shade(0.74f)
                                            ),
                                            startY = winTop,
                                            endY = winTop + winH
                                        )

                                        val bandPath = Path().apply {
                                            moveTo(currentLeft, winTop)
                                            lineTo(rightX + 1.5f, winTop)
                                            quadraticTo(
                                                rightX - 2.2f, winTop + winH * 0.35f,
                                                rightX + 1.5f, winTop + winH * 0.68f
                                            )
                                            quadraticTo(
                                                rightX + 2.5f, winTop + winH * 0.86f,
                                                rightX, winTop + winH
                                            )
                                            lineTo(currentLeft, winTop + winH)
                                            close()
                                        }
                                        drawPath(path = bandPath, brush = paintBrush)

                                        if (drawnLayers > 0) {
                                            drawLine(
                                                color = Color(0x33190E05),
                                                start = Offset(currentLeft, winTop),
                                                end = Offset(currentLeft, winTop + winH),
                                                strokeWidth = 1.2f
                                            )
                                        }
                                        currentLeft = rightX
                                        drawnLayers++
                                    }
                                }
                            }
                        }
                    }

                    // Sombra suave da borda esquerda da janela recortada
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                if (isDarkTheme) Color(0x6B000000) else Color(0x3D231608),
                                Color.Transparent
                            ),
                            startX = winLeft,
                            endX = winLeft + winW * 0.14f
                        ),
                        topLeft = Offset(winLeft, winTop),
                        size = Size(winW * 0.14f, winH)
                    )
                }
            }

            // 2) Drawable do tubo horizontal (tampinha à esquerda)
            Image(
                painter = painterResource(id = R.drawable.tube_atelier_oil_horiz),
                contentDescription = "Tubo de tinta a óleo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            // 3) Reflexo cilíndrico horizontal + marcações de escala (25%, 50%, 75%)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val winLeft = size.width * 0.275f
                val winTop = size.height * 0.258f
                val winW = size.width * 0.365f
                val winH = size.height * 0.484f

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0x30191006),
                            0.20f to Color(0x34FFFFFF),
                            0.46f to Color(0x0AFFFFFF),
                            0.78f to Color(0x0A000000),
                            1.00f to Color(0x3A140C05)
                        ),
                        startY = winTop,
                        endY = winTop + winH
                    ),
                    topLeft = Offset(winLeft, winTop),
                    size = Size(winW, winH),
                    cornerRadius = CornerRadius(6f, 6f)
                )

                val tickColor = if (isDarkTheme) Color(0x6BEDD59B) else Color(0x7A412D10)
                listOf(0.25f to 6f, 0.50f to 10f, 0.75f to 6f).forEach { (frac, len) ->
                    val x = winLeft + winW * frac
                    drawLine(
                        color = tickColor,
                        start = Offset(x, winTop + winH - len - 2f),
                        end = Offset(x, winTop + winH - 2f),
                        strokeWidth = 1.5f
                    )
                }
            }
        }

        TubeTotalBadge(
            palette = palette,
            committedEntries = committedEntries,
            liveDragSwatchIdProvider = liveDragSwatchIdProvider,
            liveDragIntProvider = liveDragIntProvider,
            plaquePctColor = plaquePctColor,
            surfacePillBg = surfacePillBg,
            modifier = Modifier.offset(y = (-4).dp)
        )
    }
}

@Composable
private fun TubeTotalBadge(
    palette: List<ColorSwatch>,
    committedEntries: Map<String, Int>,
    liveDragSwatchIdProvider: () -> String?,
    liveDragIntProvider: () -> Int,
    plaquePctColor: Color,
    surfacePillBg: Color,
    modifier: Modifier = Modifier
) {
    val dragId = liveDragSwatchIdProvider()
    val dragPct = liveDragIntProvider()
    val totalSum = palette.sumOf { s ->
        if (dragId == s.id) dragPct else (committedEntries[s.id] ?: 0)
    }.coerceIn(0, 100)
    val isFull = totalSum >= 100

    if (isFull) {
        Box(
            modifier = modifier
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFECD59C), Color(0xFFC8A04D))))
                .border(1.dp, Color(0xFF8C6A27), CircleShape)
                .padding(horizontal = 15.dp, vertical = 4.dp)
        ) {
            Text(
                text = "100%",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = Color(0xFF211506)
            )
        }
    } else {
        Surface(
            color = surfacePillBg,
            shape = CircleShape,
            border = BorderStroke(1.dp, GameTheme.colors.border),
            shadowElevation = 2.dp,
            modifier = modifier
        ) {
            Text(
                text = "$totalSum%",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = plaquePctColor,
                modifier = Modifier.padding(horizontal = 15.dp, vertical = 4.dp)
            )
        }
    }
}
