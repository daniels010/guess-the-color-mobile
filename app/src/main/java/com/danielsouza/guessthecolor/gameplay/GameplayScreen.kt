package com.danielsouza.guessthecolor.gameplay

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielsouza.guessthecolor.core.domain.model.ColorRgb
import com.danielsouza.guessthecolor.core.domain.model.ColorSwatch
import com.danielsouza.guessthecolor.core.domain.model.TargetShape
import com.danielsouza.guessthecolor.ui.components.AtelierFrameBox
import com.danielsouza.guessthecolor.ui.screens.GalleryBrassHeaderPlaque
import com.danielsouza.guessthecolor.ui.theme.GameTheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.zIndex

private fun ColorRgb.toComposeColor(): Color = Color(r, g, b)

private fun ColorRgb.isLight(): Boolean = (0.299 * r + 0.587 * g + 0.114 * b) > 170

private fun performSoftTick(context: Context, isCommit: Boolean = false) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (!vibrator.hasVibrator()) return

        val durationMs = if (isCommit) 24L else 15L
        val amplitude = if (vibrator.hasAmplitudeControl()) {
            if (isCommit) 150 else 95
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
    } catch (_: Exception) {
        // Ignora silenciosamente se o aparelho não suportar vibração
    }
}

@Composable
fun GameplayScreen(
    controller: GameplayController,
    onBackToMenu: () -> Unit
) {
    val colors = GameTheme.colors
    val isDarkTheme = colors.background.luminance() < 0.5f
    val state by controller.uiState.collectAsState()
    val round = state.round ?: return
    val palette = round.modeConfig.palette

    val plaqueNumColor = if (isDarkTheme) Color(0xFFEDD59B) else Color(0xFF6E5118)
    val plaquePctColor = if (isDarkTheme) Color(0xFFD4B161) else Color(0xFFAE822B)
    val surfacePillBg = if (isDarkTheme) Color(0xE6191817) else Color(0xEEFAF6EE)

    // Estado local de arraste: lido apenas via lambda dentro do Canvas do tubo e do dock (zero recomposição da moldura!)
    var liveDragSwatchId by remember { mutableStateOf<String?>(null) }
    var liveDragFloat by remember { mutableFloatStateOf(0f) }
    var liveDragInt by remember { mutableIntStateOf(0) }

    val shakeOffset = remember { Animatable(0f) }
    val shakeRotation = remember { Animatable(0f) }
    val capBumpOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.phase) {
        if (state.phase is GameplayPhase.Mixing) {
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 1100
                    -14f at 120; 14f at 240; -12f at 380; 12f at 520
                    -8f at 680; 8f at 820; -4f at 960; 0f at 1100
                }
            )
        }
    }
    LaunchedEffect(state.phase) {
        if (state.phase is GameplayPhase.Mixing) {
            shakeRotation.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 1100
                    -6f at 120; 6f at 240; -5f at 380; 5f at 520
                    -3f at 680; 3f at 820; 0f at 1100
                }
            )
        }
    }

    fun triggerCapBump() {
        scope.launch {
            capBumpOffset.snapTo(0f)
            capBumpOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 220
                    -6f at 55; 6f at 110; -3f at 165; 0f at 220
                }
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                // Iluminação de teto da galeria (idêntica ao Menu, Fases e Ranking)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            if (isDarkTheme) Color(0x1AFFE8B4) else Color(0x38FFF7E0),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.16f),
                        radius = size.width * 0.95f
                    )
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (isDarkTheme) 0.08f else 0.03f),
                            Color.Transparent,
                            Color.Black.copy(alpha = if (isDarkTheme) 0.30f else 0.13f)
                        )
                    )
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // 1. TOP HUD (Plaquinha de Latão centralizada + Cronômetro + Barra de Tempo)
            AtelierTopHud(
                levelNumber = round.levelNumber,
                remainingSeconds = state.remainingSeconds,
                timeLimitSeconds = round.modeConfig.timeLimitSeconds,
                potentialMaxScore = state.potentialMaxScore,
                isDarkTheme = isDarkTheme,
                plaqueNumColor = plaqueNumColor,
                plaquePctColor = plaquePctColor,
                surfacePillBg = surfacePillBg,
                onBackToMenu = onBackToMenu
            )

            // 2. PALCO CENTRAL (Obra-Alvo emoldurada + Tubo Esguio 60fps Cap 100%)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Quadro da Obra-Alvo com Passe-Partout Neutro Generoso (16dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AtelierFrameBox(
                            isDarkTheme = isDarkTheme,
                            borderWidth = 5.5.dp,
                            shadowElevation = 12.dp,
                            shadowOffsetX = 0.dp,
                            shadowOffsetY = 6.dp,
                            shadowAlpha = if (isDarkTheme) 0.72f else 0.34f,
                            innerShadowStrength = 0.40f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFFFAF6EE))
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                TargetShapeBox(
                                    shape = round.shape,
                                    color = round.targetColor.toComposeColor()
                                )
                            }
                        }

                        Surface(
                            color = surfacePillBg,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colors.border),
                            shadowElevation = 1.dp
                        ) {
                            Text(
                                text = round.title.ifBlank { "Cor Alvo" },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = plaqueNumColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Tubo Esguio de Mistura (60fps zero-lag durante o arraste)
                    AtelierPaintTube(
                        palette = palette,
                        committedEntries = state.entries,
                        liveDragSwatchIdProvider = { liveDragSwatchId },
                        liveDragFloatProvider = { liveDragFloat },
                        liveDragIntProvider = { liveDragInt },
                        phase = state.phase,
                        isDarkTheme = isDarkTheme,
                        plaquePctColor = plaquePctColor,
                        surfacePillBg = surfacePillBg,
                        modifier = Modifier.graphicsLayer {
                            translationX = shakeOffset.value + capBumpOffset.value
                            rotationZ = shakeRotation.value
                        }
                    )
                }

                if (state.phase is GameplayPhase.Mixing) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = surfacePillBg,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Text(
                            text = "Misturando pigmentos...",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = plaquePctColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 3. FAIXA DE AÇÕES (Limpar + Botão Dourado Misturar)
            val totalFilled = state.entries.values.sum()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { controller.clearTube() },
                    enabled = totalFilled > 0 && state.phase is GameplayPhase.Selecting,
                    color = surfacePillBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .height(42.dp)
                        .alpha(if (totalFilled > 0) 1f else 0.45f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Limpar",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Limpar",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }
                }

                val mixEnabled = state.canConfirm && state.phase is GameplayPhase.Selecting
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .alpha(if (mixEnabled) 1f else 0.45f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFECD59C), Color(0xFFC8A04D))
                            )
                        )
                        .border(1.dp, Color(0xFF8C6A27), RoundedCornerShape(12.dp))
                        .clickable(enabled = mixEnabled) { controller.confirmMix() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Misturar",
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF211506)
                    )
                }
            }

            // 4. DOCK DE PIGMENTOS (Arraste ↑/↓ 60fps · Commit ao soltar)
            AtelierPigmentDock(
                palette = palette,
                committedEntries = state.entries,
                liveDragSwatchIdProvider = { liveDragSwatchId },
                liveDragIntProvider = { liveDragInt },
                plaqueNumColor = plaqueNumColor,
                surfacePillBg = surfacePillBg,
                onLiveDragUpdate = { id, pctFloat, pctInt ->
                    liveDragSwatchId = id
                    liveDragFloat = pctFloat
                    if (liveDragInt != pctInt) liveDragInt = pctInt
                },
                onCommitSwatchPercent = { id, finalPct ->
                    liveDragSwatchId = null
                    controller.selectSwatch(id)
                    controller.startDrag()
                    controller.updateDragPercent(finalPct)
                    controller.commitDrag()
                },
                onHitCap = { triggerCapBump() }
            )
        }

        // MODAL DE RESULTADO EMOLDURADO COM ANIMAÇÃO DO PINCEL
        val finishedPhase = state.phase as? GameplayPhase.Finished
        AnimatedVisibility(
            visible = finishedPhase != null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAD100D0A))
            )
        }

        AnimatedVisibility(
            visible = finishedPhase != null,
            enter = fadeIn(tween(200)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.94f, animationSpec = tween(160)),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 20.dp)
        ) {
            if (finishedPhase != null) {
                AtelierResultModal(
                    targetColor = round.targetColor,
                    phase = finishedPhase,
                    isDarkTheme = isDarkTheme,
                    hasNextLevel = round.levelNumber < state.totalRounds,
                    onRetry = { controller.loadLevel(round.levelNumber) },
                    onNext = { controller.loadLevel(round.levelNumber + 1) },
                    onBackToMenu = onBackToMenu
                )
            }
        }
    }
}

@Composable
private fun AtelierTopHud(
    levelNumber: Int,
    remainingSeconds: Int,
    timeLimitSeconds: Int,
    potentialMaxScore: Int,
    isDarkTheme: Boolean,
    plaqueNumColor: Color,
    plaquePctColor: Color,
    surfacePillBg: Color,
    onBackToMenu: () -> Unit
) {
    val colors = GameTheme.colors
    val targetProgress = (remainingSeconds.toFloat() / timeLimitSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 850, easing = LinearEasing),
        label = "timer_progress"
    )
    val isUrgent = remainingSeconds <= 10

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
        ) {
            Surface(
                onClick = onBackToMenu,
                color = surfacePillBg,
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(38.dp)
                    .align(Alignment.CenterStart)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            GalleryBrassHeaderPlaque(
                title = "Fase $levelNumber",
                isDarkTheme = isDarkTheme,
                modifier = Modifier
                    .size(width = 136.dp, height = 31.dp)
                    .align(Alignment.Center)
            )

            Surface(
                color = surfacePillBg,
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(
                    1.dp,
                    if (isUrgent) Color(0x8CC0392B) else colors.border
                ),
                shadowElevation = 2.dp,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Text(
                    text = "${remainingSeconds}s",
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isUrgent) Color(0xFFC0392B) else plaqueNumColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val barColor = when {
                remainingSeconds <= 5 -> Color(0xFFC0392B)
                remainingSeconds <= 15 -> Color(0xFFD4922A)
                else -> plaquePctColor
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(colors.border.copy(alpha = 0.55f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress)
                        .clip(CircleShape)
                        .background(barColor)
                )
            }
            Text(
                text = "Máx ${"%,d".format(potentialMaxScore).replace(',', '.')}",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun TargetShapeBox(shape: TargetShape, color: Color) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (shape) {
            TargetShape.SQUIRCLE -> Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(26))
                    .background(color)
                    .border(0.8.dp, Color.Black.copy(alpha = 0.06f), RoundedCornerShape(26))
            )
            TargetShape.CIRCLE -> Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(color)
                    .border(0.8.dp, Color.Black.copy(alpha = 0.06f), CircleShape)
            )
            TargetShape.DIAMOND -> Box(
                Modifier
                    .fillMaxSize(0.74f)
                    .rotate(45f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(color)
            )
            TargetShape.HEXAGON -> Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.02f)
                    lineTo(w * 0.95f, h * 0.26f)
                    lineTo(w * 0.95f, h * 0.74f)
                    lineTo(w * 0.5f, h * 0.98f)
                    lineTo(w * 0.05f, h * 0.74f)
                    lineTo(w * 0.05f, h * 0.26f)
                    close()
                }
                drawPath(path, color = color)
            }
        }
    }
}

@Composable
private fun AtelierPaintTube(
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
    val tubeShape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    val tubeBg = if (isDarkTheme) Color(0xDB1C1A18) else Color(0xD6FAF6EE)
    val baseOutline = if (isDarkTheme) Color(0xFF8F743C) else Color(0xFFA68C53)

    Column(
        modifier = modifier.width(66.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Tampinha de latão do tubo
        Box(
            modifier = Modifier
                .width(26.dp)
                .height(10.dp)
                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 1.dp, bottomEnd = 1.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF8B6A28), Color(0xFFE5CB85), Color(0xFFB58D3C))
                    )
                )
                .border(0.8.dp, Color(0x8C38260A), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
        )

        Box(
            modifier = Modifier
                .offset(y = (-1).dp)
                .width(56.dp)
                .height(198.dp)
                .clip(tubeShape)
                .background(tubeBg)
                .border(2.dp, baseOutline, tubeShape)
        ) {
            // Desenho direto no Canvas lendo o arraste só na fase de draw (zero recomposição!)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dragId = liveDragSwatchIdProvider()
                val dragPct = liveDragFloatProvider()
                val w = size.width
                val h = size.height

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
                val totalFillHeight = h * fillRatio

                when (phase) {
                    is GameplayPhase.Mixing -> {
                        drawRect(
                            color = phase.previewMixedColor.toComposeColor(),
                            topLeft = Offset(0f, h - totalFillHeight),
                            size = Size(w, totalFillHeight)
                        )
                    }
                    is GameplayPhase.Finished -> {
                        drawRect(
                            color = phase.result.mixedColor.toComposeColor(),
                            topLeft = Offset(0f, h - totalFillHeight),
                            size = Size(w, totalFillHeight)
                        )
                    }
                    GameplayPhase.Selecting -> {
                        if (totalSum > 0f) {
                            var currentBottom = h
                            palette.forEach { swatch ->
                                val pct = if (dragId == swatch.id) dragPct else (committedEntries[swatch.id]?.toFloat() ?: 0f)
                                if (pct > 0f) {
                                    val bandH = totalFillHeight * (pct / totalSum)
                                    val topY = (currentBottom - bandH).coerceAtLeast(0f)
                                    drawRect(
                                        color = swatch.color.toComposeColor(),
                                        topLeft = Offset(0f, topY),
                                        size = Size(w, currentBottom - topY)
                                    )
                                    currentBottom = topY
                                }
                            }
                        }
                    }
                }
            }

            // Brilho sutil de vidro + marcações de escala (25%, 50%, 75%)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to Color.White.copy(alpha = 0.25f),
                            0.25f to Color.White.copy(alpha = 0.05f),
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.08f)
                        )
                    )
            )
            val tickColor = if (isDarkTheme) Color(0x4DEDD59B) else Color(0x596E5118)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(vertical = 46.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Box(Modifier.width(9.dp).height(1.dp).background(tickColor))
                Box(Modifier.width(9.dp).height(1.dp).background(tickColor))
                Box(Modifier.width(9.dp).height(1.dp).background(tickColor))
            }
        }

        Spacer(Modifier.height(6.dp))

        TubeTotalBadge(
            palette = palette,
            committedEntries = committedEntries,
            liveDragSwatchIdProvider = liveDragSwatchIdProvider,
            liveDragIntProvider = liveDragIntProvider,
            plaquePctColor = plaquePctColor,
            surfacePillBg = surfacePillBg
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
    surfacePillBg: Color
) {
    val dragId = liveDragSwatchIdProvider()
    val dragPct = liveDragIntProvider()
    val totalSum = palette.sumOf { s ->
        if (dragId == s.id) dragPct else (committedEntries[s.id] ?: 0)
    }.coerceIn(0, 100)
    val isFull = totalSum >= 100

    if (isFull) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFECD59C), Color(0xFFC8A04D))))
                .border(1.dp, Color(0xFF8C6A27), CircleShape)
                .padding(horizontal = 9.dp, vertical = 2.dp)
        ) {
            Text(
                text = "100%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF211506)
            )
        }
    } else {
        Surface(
            color = surfacePillBg,
            shape = CircleShape,
            border = BorderStroke(1.dp, GameTheme.colors.border),
            shadowElevation = 1.dp
        ) {
            Text(
                text = "$totalSum%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = plaquePctColor,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun AtelierPigmentDock(
    palette: List<ColorSwatch>,
    committedEntries: Map<String, Int>,
    liveDragSwatchIdProvider: () -> String?,
    liveDragIntProvider: () -> Int,
    plaqueNumColor: Color,
    surfacePillBg: Color,
    onLiveDragUpdate: (String?, Float, Int) -> Unit,
    onCommitSwatchPercent: (String, Int) -> Unit,
    onHitCap: () -> Unit
) {
    val colors = GameTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val fullRangePx = with(density) { 180.dp.toPx() }
    val latestCommitted by rememberUpdatedState(committedEntries)

    Surface(
        color = surfacePillBg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val activeDragId = liveDragSwatchIdProvider()
            val activeDragPct = liveDragIntProvider()
            val activeSwatch = palette.firstOrNull { it.id == activeDragId }
            val headerHint = if (activeSwatch != null) {
                "${activeSwatch.name} · $activeDragPct%"
            } else {
                "Arraste ↑ para adicionar · ↓ para reduzir (cap 100%)"
            }
            Text(
                text = headerHint,
                fontSize = 10.5.sp,
                fontWeight = if (activeSwatch != null) FontWeight.Bold else FontWeight.Medium,
                color = if (activeSwatch != null) plaqueNumColor else colors.textSecondary
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                palette.forEach { swatch ->
                    val isBeingDragged = activeDragId == swatch.id
                    val pct = if (isBeingDragged) activeDragPct else (committedEntries[swatch.id] ?: 0)
                    val hasDose = pct > 0
                    val arrowColor = if (swatch.color.isLight()) Color(0xFF4A3714) else Color(0xFFFAF6EE)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .pointerInput(swatch.id) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startY = down.position.y
                                    val currentMap = latestCommitted
                                    val startPct = currentMap[swatch.id] ?: 0
                                    val otherSum = currentMap
                                        .filterKeys { it != swatch.id }
                                        .values
                                        .sum()
                                    val maxAllowed = (100 - otherSum).coerceIn(0, 100)

                                    if (maxAllowed == 0 && startPct == 0) {
                                        onHitCap()
                                        performSoftTick(context, isCommit = true)
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            if (ev.changes.none { it.pressed }) break
                                        }
                                        return@awaitEachGesture
                                    }

                                    onLiveDragUpdate(swatch.id, startPct.toFloat(), startPct)

                                    var dragged = false
                                    var hitCapFlag = false
                                    var lastHapticStep = startPct / 5
                                    var currentPct = startPct

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull() ?: break
                                        if (!change.pressed) {
                                            val finalPct = if (!dragged) {
                                                val tapped = (startPct + 5).coerceAtMost(maxAllowed)
                                                if (tapped == startPct && maxAllowed <= startPct) onHitCap()
                                                tapped
                                            } else {
                                                currentPct
                                            }
                                            onCommitSwatchPercent(swatch.id, finalPct)
                                            performSoftTick(context, isCommit = true)
                                            break
                                        }

                                        val deltaY = startY - change.position.y
                                        if (abs(deltaY) > 10f) dragged = true

                                        val rawFloat = startPct + (deltaY / fullRangePx) * 100f
                                        if (rawFloat > maxAllowed && !hitCapFlag) {
                                            hitCapFlag = true
                                            onHitCap()
                                            performSoftTick(context, isCommit = true)
                                        } else if (rawFloat <= maxAllowed) {
                                            hitCapFlag = false
                                        }

                                        val clampedFloat = rawFloat.coerceIn(0f, maxAllowed.toFloat())
                                        val clamped = clampedFloat.roundToInt().coerceIn(0, maxAllowed)
                                        onLiveDragUpdate(swatch.id, clampedFloat, clamped)
                                        if (clamped != currentPct) {
                                            currentPct = clamped
                                            val step = clamped / 5
                                            if (step != lastHapticStep || clamped == 0 || clamped == maxAllowed) {
                                                lastHapticStep = step
                                                performSoftTick(context, isCommit = false)
                                            }
                                        }
                                        change.consume()
                                    }
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (hasDose) "$pct%" else "",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = plaqueNumColor,
                            modifier = Modifier.height(14.dp)
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .graphicsLayer {
                                    scaleX = if (isBeingDragged) 1.08f else 1f
                                    scaleY = if (isBeingDragged) 1.08f else 1f
                                    translationY = if (isBeingDragged) -6f else 0f
                                }
                                .clip(RoundedCornerShape(11.dp))
                                .background(swatch.color.toComposeColor())
                                .border(
                                    width = if (isBeingDragged || hasDose) 2.dp else 1.5.dp,
                                    color = when {
                                        isBeingDragged -> Color(0xFFE5CB85)
                                        hasDose -> Color(0xFFC59B43)
                                        else -> Color(0x738A6C2A)
                                    },
                                    shape = RoundedCornerShape(11.dp)
                                )
                                .padding(bottom = 4.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Text(
                                text = if (hasDose) "↕" else "↑",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = arrowColor.copy(alpha = 0.80f)
                            )
                        }

                        Text(
                            text = swatch.name.take(4),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AtelierResultModal(
    targetColor: ColorRgb,
    phase: GameplayPhase.Finished,
    isDarkTheme: Boolean,
    hasNextLevel: Boolean,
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

    AtelierFrameBox(
        isDarkTheme = isDarkTheme,
        borderWidth = 5.5.dp,
        shadowElevation = 20.dp,
        shadowOffsetX = 0.dp,
        shadowOffsetY = 10.dp,
        shadowAlpha = 0.65f,
        innerShadowStrength = 0.32f,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFFAF6EE))
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val badgeBg = if (res.passed) {
                Brush.verticalGradient(listOf(Color(0xFFF3DC9B), Color(0xFFC99E46)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFFEBD7D2), Color(0xFFDDC0B9)))
            }
            Box(
                modifier = Modifier
                    .alpha(if (isPainting) 0.35f else 1f)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = when {
                        res.passed && res.accuracyPercent >= 90.0 -> "★ MAESTRIA DESBLOQUEADA"
                        res.passed -> "FASE CONCLUÍDA"
                        phase.timedOutEmpty -> "TEMPO ESGOTADO"
                        else -> "TENTE CHEGAR A ≥ 70%"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = if (res.passed) Color(0xFF231708) else Color(0xFF7C2418)
                )
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "${"%.0f".format(displayedAccuracy)}%",
                style = MaterialTheme.typography.displaySmall,
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6E5118)
            )

            Text(
                text = "${"%,d".format(res.score).replace(',', '.')} pts · ${res.remainingSeconds}s restantes",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFAE822B),
                modifier = Modifier.alpha(if (isPainting) 0.35f else 1f)
            )

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(10f)
                    .background(Color(0xFFF2ECE0), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFFDFD5C2), RoundedCornerShape(12.dp))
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
                            .aspectRatio(1.15f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(targetColor.toComposeColor())
                            .border(0.8.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                    )
                    Text(
                        text = "Cor Alvo",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF5C564C)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    BrushRevealSwatch(
                        mixedColor = res.mixedColor.toComposeColor(),
                        progress = p,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.15f)
                    )
                    Text(
                        text = "Sua Mistura",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF5C564C)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "↻ Rever pincelada",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8E681E),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { replayKey++ }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onRetry,
                    color = Color(0xFFFFFDF8),
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, Color(0xFFCBBDA3)),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Tentar de novo",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4A3714)
                        )
                    }
                }

                val nextEnabled = res.passed && hasNextLevel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .alpha(if (nextEnabled) 1f else 0.45f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFFECD59C), Color(0xFFC8A04D)))
                        )
                        .border(1.dp, Color(0xFF8C6A27), RoundedCornerShape(11.dp))
                        .clickable(enabled = nextEnabled, onClick = onNext),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Próxima Fase",
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF211506)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            TextButton(onClick = onBackToMenu) {
                Text(
                    text = "Voltar ao Menu",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF6E5118)
                )
            }
        }
    }
}

private fun paintEdgeY(
    x: Float,
    w: Float,
    h: Float,
    progress: Float,
    sweepPhase: Double
): Float {
    // Sobe até 1.06 para cobrir 100% da borda superior antes da animação acabar (zero snap!)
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