package com.danielsouza.guessthecolor.gameplay

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.danielsouza.guessthecolor.R
import com.danielsouza.guessthecolor.core.catalog.ArtworkInfo
import com.danielsouza.guessthecolor.core.domain.model.ColorRgb
import com.danielsouza.guessthecolor.core.domain.model.ColorSwatch
import com.danielsouza.guessthecolor.ui.components.AtelierFrameBox
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun AtelierResultModal(
    mode: GamePlayMode,
    artwork: ArtworkInfo?,
    targetColor: ColorRgb,
    palette: List<ColorSwatch>,
    usedEntries: Map<String, Int>,
    phase: GameplayPhase.Finished,
    isDarkTheme: Boolean,
    hasNextRound: Boolean,
    onRetry: () -> Unit,
    onNext: () -> Unit,
    onBackToMenu: () -> Unit
) {
    val res = phase.result
    var replayKey by remember { mutableIntStateOf(0) }
    val brushProgress = remember { Animatable(0f) }

    LaunchedEffect(replayKey, res.mixedColor) {
        brushProgress.snapTo(0f)
        brushProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 1850,
                easing = CubicBezierEasing(0.16f, 0.84f, 0.28f, 1.0f)
            )
        )
    }

    val p = brushProgress.value
    val isPainting = p < 0.99f
    val displayedAccuracy = res.accuracyPercent * p

    val earnedStars = when {
        res.passed && res.accuracyPercent >= 90.0 -> 3
        res.passed -> 2
        !phase.timedOutEmpty && res.accuracyPercent >= 40.0 -> 1
        else -> 0
    }

    val plaqueTitle = when {
        res.passed && res.accuracyPercent >= 90.0 -> "★ MAESTRIA DESBLOQUEADA"
        res.passed && mode == GamePlayMode.MULTIPLAYER -> "RODADA CONCLUÍDA"
        res.passed -> "FASE CONCLUÍDA"
        phase.timedOutEmpty -> "TEMPO ESGOTADO"
        else -> "TENTE CHEGAR A ≥ 70%"
    }

    val linenRes = if (isDarkTheme) R.drawable.canvas_dark_bg else R.drawable.splash_linen_bg
    val woodRes = if (isDarkTheme) R.drawable.palette_atelier_wood_dark else R.drawable.palette_atelier_wood_light
    val scoreNumColor = when {
        !res.passed && isDarkTheme -> Color(0xFFE08272)
        !res.passed -> Color(0xFF8C2D1F)
        isDarkTheme -> Color(0xFFEDD59B)
        else -> Color(0xFF6E5118)
    }
    val scoreMetaColor = if (isDarkTheme) Color(0xFFD4B161) else Color(0xFFAE822B)
    val captionColor = if (isDarkTheme) Color(0xFFCBBDA3) else Color(0xFF5C4B32)
    val usedSwatches = palette.mapNotNull { swatch ->
        val pct = usedEntries[swatch.id] ?: 0
        if (pct > 0) swatch to pct else null
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        AtelierFrameBox(
            isDarkTheme = isDarkTheme,
            borderWidth = 5.5.dp,
            shadowElevation = 20.dp,
            shadowOffsetX = 5.dp,
            shadowOffsetY = 10.dp,
            shadowAlpha = 0.68f,
            innerShadowStrength = 0.36f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
            ) {
                Image(
                    painter = painterResource(id = linenRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                colors = if (isDarkTheme) {
                                    listOf(Color(0x12FFE8B4), Color(0x3812100E), Color(0x6B000000))
                                } else {
                                    listOf(Color(0x4DFFFAEE), Color(0x24FAF5EA), Color(0x1A503818))
                                }
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 22.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (star in 1..3) {
                            val lit = !isPainting && star <= earnedStars
                            val starScale by animateFloatAsState(
                                targetValue = if (lit) 1.15f else 0.90f,
                                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
                                label = "resultStar_$star"
                            )
                            Text(
                                text = "★",
                                fontSize = 15.sp,
                                color = when {
                                    lit -> Color(0xFFC8972E)
                                    isDarkTheme -> Color(0xFF423B31)
                                    else -> Color(0xFFD6C9B0)
                                },
                                modifier = Modifier.graphicsLayer {
                                    scaleX = starScale
                                    scaleY = starScale
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = "${"%.0f".format(displayedAccuracy)}%",
                        style = MaterialTheme.typography.displaySmall,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = scoreNumColor
                    )

                    Text(
                        text = "${"%,d".format(res.score).replace(',', '.')} pts · ${res.remainingSeconds}s restantes",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = scoreMetaColor,
                        modifier = Modifier.alpha(if (isPainting) 0.35f else 1f)
                    )

                    if (artwork != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${artwork.title} · ${artwork.museum}",
                            fontSize = 10.5.sp,
                            color = captionColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(10f)
                            .background(
                                color = if (isDarkTheme) Color(0xAD1A1713) else Color(0xB8F6F0E4),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isDarkTheme) Color(0x47D4B161) else Color(0x8CC4AE86),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.20f)
                                    .background(Color(0xFFFAF6EE), RoundedCornerShape(10.dp))
                                    .border(1.5.dp, Color(0x78AE822B), RoundedCornerShape(10.dp))
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(targetColor.toComposeColor())
                                )
                            }
                            Text(
                                text = "COR ALVO",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                color = captionColor
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.20f)
                                    .background(Color(0xFFFAF6EE), RoundedCornerShape(10.dp))
                                    .border(1.5.dp, Color(0x78AE822B), RoundedCornerShape(10.dp))
                                    .padding(4.dp)
                            ) {
                                BrushRevealSwatch(
                                    mixedColor = res.mixedColor.toComposeColor(),
                                    progress = p,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(
                                text = "SUA MISTURA",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                color = captionColor
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = "↻ Rever pincelada",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkTheme) Color(0xFFE2C278) else Color(0xFF8E681E),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { replayKey++ }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )

                    Spacer(Modifier.height(6.dp))

                    val recipeShape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(recipeShape)
                            .border(
                                width = 1.2.dp,
                                color = if (isDarkTheme) Color(0x61D4AD66) else Color(0x7A92622A),
                                shape = recipeShape
                            )
                    ) {
                        Image(
                            painter = painterResource(id = woodRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = if (isDarkTheme) {
                                            listOf(Color(0x29FFEABE), Color(0x291C0F05), Color(0x800C0602))
                                        } else {
                                            listOf(Color(0x47FFF8E4), Color(0x0AB9884A), Color(0x3D623C16))
                                        }
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (isDarkTheme) Color(0x8C140B04) else Color(0xA6FAF2E0),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDarkTheme) Color(0x38E2BC6E) else Color(0x3D91622A)
                                )
                            ) {
                                Text(
                                    text = "SUA RECEITA NO GODÊ",
                                    color = if (isDarkTheme) Color(0xFFEFDCB9) else Color(0xFF4A2E10),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }

                            if (usedSwatches.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (isDarkTheme) Color(0x8C140B04) else Color(0x9EFAF2E0)
                                ) {
                                    Text(
                                        text = "Nenhum pigmento dosado a tempo",
                                        color = if (isDarkTheme) Color(0xFFE4D2B0) else Color(0xFF5B3A14),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    usedSwatches.forEach { (swatch, pct) ->
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = if (isDarkTheme) Color(0xAD140B04) else Color(0xB8FAF2E0),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isDarkTheme) Color(0x52E2BC6E) else Color(0x4D8A5C26)
                                            )
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.padding(start = 4.dp, end = 7.dp, top = 3.dp, bottom = 3.dp)
                                            ) {
                                                MiniRecipeDab(
                                                    rgb = swatch.color,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "$pct%",
                                                    color = if (isDarkTheme) Color(0xFFF4DCA1) else Color(0xFF3E250C),
                                                    style = TextStyle(
                                                        fontSize = 10.sp,
                                                        lineHeight = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                        lineHeightStyle = LineHeightStyle(
                                                            alignment = LineHeightStyle.Alignment.Center,
                                                            trim = LineHeightStyle.Trim.Both
                                                        )
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onRetry,
                            color = if (isDarkTheme) Color(0xFF2B2620) else Color(0xFFFFFDF8),
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(1.dp, if (isDarkTheme) Color(0xFF524636) else Color(0xFFCBBDA3)),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Tentar de novo",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkTheme) Color(0xFFEDD59B) else Color(0xFF4A3714)
                                )
                            }
                        }

                        val nextEnabled = (mode == GamePlayMode.MULTIPLAYER) || (res.passed && hasNextRound)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .alpha(if (nextEnabled) 1f else 0.45f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFFF0D9A0), Color(0xFFD4AD5A), Color(0xFFB38632)),
                                        start = Offset(0f, 0f),
                                        end = Offset(220f, 100f)
                                    )
                                )
                                .border(1.dp, Color(0xFF8C6A27), RoundedCornerShape(11.dp))
                                .clickable(enabled = nextEnabled, onClick = onNext),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (mode == GamePlayMode.MULTIPLAYER) "Próxima Obra" else "Próxima Fase",
                                style = MaterialTheme.typography.titleSmall,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF211506)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = if (mode == GamePlayMode.STORY) "Voltar às Fases" else "Voltar ao Menu",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDarkTheme) Color(0xFFD4B161) else Color(0xFF6E5118),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onBackToMenu)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
                .alpha(if (isPainting) 0.55f else 1f)
                .width(214.dp)
                .height(36.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = Color(0x66140A02),
                    spotColor = Color(0x80140A02)
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.plaque_atelier_brass),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                text = plaqueTitle,
                color = if (res.passed) Color(0xFF3E2908) else Color(0xFF5C1C12),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.0.sp,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
private fun MiniRecipeDab(
    rgb: ColorRgb,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val r = minOf(size.width, size.height) * 0.44f
        val c = Offset(size.width / 2f, size.height / 2f)
        val dark = rgb.shade(0.75f)
        val light = if (rgb.isLight()) rgb.shift(10, 8, 4) else rgb.shift(36, 30, 20)

        drawCircle(color = dark, radius = r, center = Offset(c.x + 0.8f, c.y + 1.0f))
        drawCircle(color = rgb.toComposeColor(), radius = r * 0.92f, center = c)
        val stroke = Path().apply {
            moveTo(c.x - r * 0.55f, c.y + r * 0.05f)
            quadraticTo(c.x - r * 0.35f, c.y - r * 0.58f, c.x + r * 0.42f, c.y - r * 0.40f)
        }
        drawPath(
            path = stroke,
            color = light.copy(alpha = 0.90f),
            style = Stroke(width = r * 0.38f, cap = StrokeCap.Round)
        )
    }
}

private fun paintEdgeY(
    x: Float,
    w: Float,
    h: Float,
    progress: Float,
    sweepPhase: Double
): Float {
    val baseTopY = h * (1f - progress * 1.03f)
    val damp = (1f - progress).coerceIn(0f, 1f)
    val wave = (
        sin((x / w) * PI * 3.0 + sweepPhase) * damp * 6f +
            cos((x / w) * PI * 7.0) * damp * 2f
        ).toFloat()
    return (baseTopY + wave).coerceIn(0f, h)
}

@Composable
private fun BrushRevealSwatch(
    mixedColor: Color,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val sweepPhase = progress * (PI * 2.0 * 2.25)

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFAF6EE))
                .border(0.8.dp, Color.Black.copy(alpha = 0.09f), RoundedCornerShape(10.dp))
        ) {
            val w = size.width
            val h = size.height

            if (progress >= 0.995f) {
                drawRect(color = mixedColor)
            } else if (progress > 0f) {
                val fillPath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, paintEdgeY(0f, w, h, progress, sweepPhase))
                    val step = 5f
                    var x = step
                    while (x <= w) {
                        lineTo(x, paintEdgeY(x, w, h, progress, sweepPhase))
                        x += step
                    }
                    lineTo(w, paintEdgeY(w, w, h, progress, sweepPhase))
                    lineTo(w, h)
                    close()
                }
                drawPath(fillPath, color = mixedColor)
            }
        }

        if (progress in 0.01f..0.99f) {
            val fadeOut = if (progress > 0.93f) ((0.99f - progress) / 0.06f).coerceIn(0f, 1f) else 1f
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val tipX = w * (0.5f + 0.42f * sin(sweepPhase).toFloat())
                val tipY = paintEdgeY(tipX, w, h, progress, sweepPhase)
                val tiltDeg = cos(sweepPhase).toFloat() * 14f - 8f

                translate(left = tipX, top = tipY) {
                    rotate(degrees = tiltDeg, pivot = Offset.Zero) {
                        val s = 1.15f
                        val bristles = Path().apply {
                            moveTo(0f, 0f)
                            cubicTo(3f * s, -10f * s, 9f * s, -16f * s, 16f * s, -22f * s)
                            lineTo(22f * s, -16f * s)
                            cubicTo(16f * s, -9f * s, 9f * s, -3f * s, 0f, 0f)
                            close()
                        }
                        drawPath(bristles, color = mixedColor.copy(alpha = fadeOut))
                        drawPath(
                            bristles,
                            color = Color(0xFF2C1D0C).copy(alpha = 0.65f * fadeOut),
                            style = Stroke(width = 1.4f)
                        )

                        val ferrule = Path().apply {
                            moveTo(16f * s, -22f * s)
                            lineTo(25f * s, -31f * s)
                            lineTo(31f * s, -25f * s)
                            lineTo(22f * s, -16f * s)
                            close()
                        }
                        drawPath(
                            ferrule,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color(0xFFA67C2E).copy(alpha = fadeOut),
                                    Color(0xFFF2DA96).copy(alpha = fadeOut),
                                    Color(0xFF8C641C).copy(alpha = fadeOut)
                                ),
                                start = Offset(16f * s, -22f * s),
                                end = Offset(31f * s, -25f * s)
                            )
                        )

                        drawLine(
                            brush = Brush.linearGradient(
                                listOf(
                                    Color(0xFF8B5228).copy(alpha = fadeOut),
                                    Color(0xFFB8763E).copy(alpha = fadeOut),
                                    Color(0xFF5E3214).copy(alpha = fadeOut)
                                )
                            ),
                            start = Offset(28f * s, -28f * s),
                            end = Offset(58f * s, -58f * s),
                            strokeWidth = 7.5f * s,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AtelierArtworkStoryCard(
    artwork: ArtworkInfo,
    isDarkTheme: Boolean,
    isFirstOpen: Boolean,
    onDismiss: () -> Unit
) {
    val paperBg = if (isDarkTheme) {
        Brush.verticalGradient(listOf(Color(0xFF211D18), Color(0xFF171411)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFBF6EA), Color(0xFFF2E9D5)))
    }
    val inkPrimary = if (isDarkTheme) Color(0xFFF2EADC) else Color(0xFF2B2014)
    val inkSecondary = if (isDarkTheme) Color(0xFFBBA88B) else Color(0xFF6B563E)
    val dividerColor = if (isDarkTheme) Color(0x42D4B161) else Color(0x4D917038)
    val tagBg = if (isDarkTheme) Color(0x24D4B161) else Color(0x22AE822B)
    val tagInk = if (isDarkTheme) Color(0xFFEDD59B) else Color(0xFF7D5917)
    val closeBg = if (isDarkTheme) Color(0x26FFF4D6) else Color(0x1E2A1E10)
    val closeInk = if (isDarkTheme) Color(0xFFEDD59B) else Color(0xFF4A3518)

    val paragraphs = remember(artwork.story) {
        artwork.story
            .split("\n\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    val cardInteraction = remember { MutableInteractionSource() }

    AtelierFrameBox(
        isDarkTheme = isDarkTheme,
        borderWidth = 14.dp,
        tileEdges = false,
        shadowElevation = 22.dp,
        shadowOffsetX = 0.dp,
        shadowOffsetY = 12.dp,
        shadowAlpha = if (isDarkTheme) 0.85f else 0.52f,
        contactShadowAlpha = if (isDarkTheme) 0.90f else 0.58f,
        innerShadowStrength = 0.44f,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = {}
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(paperBg)
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(tagBg)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "HISTÓRIA DA OBRA · FASE ${artwork.phaseNumber.toString().padStart(2, '0')}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp,
                        color = tagInk
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 34.dp)
                ) {
                    Image(
                        painter = painterResource(id = artwork.drawableRes),
                        contentDescription = artwork.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, dividerColor, RoundedCornerShape(6.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = artwork.title,
                            fontFamily = FontFamily.Serif,
                            fontSize = 17.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${artwork.artist} · ${artwork.year}",
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = inkSecondary
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, dividerColor, dividerColor, Color.Transparent)
                            )
                        )
                )

                Spacer(Modifier.height(12.dp))

                paragraphs.forEachIndexed { idx, paragraph ->
                    if (idx > 0) Spacer(Modifier.height(10.dp))
                    Text(
                        text = paragraph,
                        fontSize = 13.sp,
                        lineHeight = 19.5.sp,
                        color = inkPrimary.copy(alpha = 0.92f)
                    )
                }

                Spacer(Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFECD59C), Color(0xFFC89F4B))
                            )
                        )
                        .border(1.dp, Color(0xFF8C6A27), RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isFirstOpen) "Começar Fase" else "Voltar à Pintura",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.3.sp,
                        color = Color(0xFF241706)
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Toque na plaquinha da obra para reler quando quiser",
                    fontSize = 10.sp,
                    color = inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Botão X declarado DEPOIS da Column para ficar sempre no topo e receber cliques (área de toque 36.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(2f)
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(closeBg)
                        .border(1.dp, dividerColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fechar",
                        tint = closeInk,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
