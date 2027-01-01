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
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.danielsouza.guessthecolor.R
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
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle

private fun ColorRgb.toComposeColor(): Color = Color(r, g, b)

private fun ColorRgb.isLight(): Boolean = (0.299 * r + 0.587 * g + 0.114 * b) > 170

private fun ColorRgb.shift(dr: Int, dg: Int, db: Int): Color = Color(
    red = (r + dr).coerceIn(0, 255),
    green = (g + dg).coerceIn(0, 255),
    blue = (b + db).coerceIn(0, 255)
)

private fun ColorRgb.shade(factor: Float): Color = Color(
    red = (r * factor).roundToInt().coerceIn(0, 255),
    green = (g * factor).roundToInt().coerceIn(0, 255),
    blue = (b * factor).roundToInt().coerceIn(0, 255)
)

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

    // Estado local de arraste: lido apenas via lambda dentro do Canvas do tubo e do godê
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
                // Iluminação unificada da galeria vinda do canto superior esquerdo
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            if (isDarkTheme) Color(0x1DFFE8B4) else Color(0x3DFFF7E0),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.28f, size.height * 0.14f),
                        radius = size.width * 1.05f
                    )
                )
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = if (isDarkTheme) 0.30f else 0.12f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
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

            // 2. PALCO CENTRAL (Obra-Alvo +5% + Tubo de Tinta a Óleo Impressionista)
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
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Quadro da Obra-Alvo com Passe-Partout Neutro (16dp) + Plaquinha de Latão
                    Column(
                        modifier = Modifier.weight(1.30f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        AtelierFrameBox(
                            isDarkTheme = isDarkTheme,
                            borderWidth = 5.5.dp,
                            shadowElevation = 13.dp,
                            shadowOffsetX = 5.dp,
                            shadowOffsetY = 8.dp,
                            shadowAlpha = if (isDarkTheme) 0.74f else 0.34f,
                            innerShadowStrength = 0.42f,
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

                        AtelierTargetBrassPlaque(
                            text = round.title.ifBlank { "Cor Alvo" }
                        )
                    }

                    // Tubo Impressionista de Tinta a Óleo (fundo vazio transparente exibindo o linho)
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
                        modifier = Modifier
                            .weight(0.84f)
                            .graphicsLayer {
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

            // 3. FAIXA DE AÇÕES (Limpar + Botão Dourado Misturar com luz Topo-Esquerda)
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
                        .shadow(
                            elevation = if (mixEnabled) 6.dp else 0.dp,
                            shape = RoundedCornerShape(12.dp),
                            ambientColor = Color(0x552D1C06),
                            spotColor = Color(0x662D1C06)
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFF0D9A0),
                                    Color(0xFFD4AD5A),
                                    Color(0xFFB38632)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(320f, 120f)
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

            // 4. GODÊ DE MADEIRA IMPRESSIONISTA (Tintas +16%, sem labels, % abaixo sumindo em 0%)
            AtelierPigmentDock(
                palette = palette,
                committedEntries = state.entries,
                liveDragSwatchIdProvider = { liveDragSwatchId },
                liveDragIntProvider = { liveDragInt },
                isDarkTheme = isDarkTheme,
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
private fun AtelierTargetBrassPlaque(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(172.dp)
            .height(32.dp)
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color(0x45180F06),
                spotColor = Color(0x55180F06)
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
            text = text.uppercase(),
            color = Color(0xFF46300A),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.1.sp,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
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
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(106.dp)
                .aspectRatio(257f / 640f),
            contentAlignment = Alignment.Center
        ) {
            // 1) Janela transparente recortada — exibe o linho real quando vazia (Claro e Escuro)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val winLeft = size.width * 0.252f
                val winTop = size.height * 0.274f
                val winW = size.width * 0.492f
                val winH = size.height * 0.369f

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
                val totalFillHeight = winH * fillRatio

                // Fundo metálico côncavo com folga segura atrás da borda opaca do PNG (zero vazamento de linho)
                val backLeft = size.width * 0.235f
                val backTop = size.height * 0.265f
                val backW = size.width * 0.530f
                val backH = size.height * 0.388f
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF3E3A34),
                            0.24f to Color(0xFF5D5850),
                            0.64f to Color(0xFF908B81),
                            0.86f to Color(0xFF757067),
                            1.00f to Color(0xFF4C4841)
                        ),
                        startX = backLeft,
                        endX = backLeft + backW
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
                    // Sombra projetada da borda esquerda cortada sobre o fundo metálico liso
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0x5214100A), Color.Transparent),
                            startX = winLeft,
                            endX = winLeft + winW * 0.26f
                        ),
                        topLeft = Offset(winLeft, winTop),
                        size = Size(winW * 0.26f, winH)
                    )

                    when (phase) {
                        is GameplayPhase.Mixing -> {
                            val mixed = phase.previewMixedColor
                            val topY = (winTop + winH) - totalFillHeight
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.00f to mixed.shade(0.80f),
                                        0.24f to mixed.shift(18, 16, 12),
                                        0.68f to mixed.toComposeColor(),
                                        1.00f to mixed.shade(0.74f)
                                    ),
                                    startX = winLeft,
                                    endX = winLeft + winW
                                ),
                                topLeft = Offset(winLeft, topY),
                                size = Size(winW, totalFillHeight)
                            )
                        }
                        is GameplayPhase.Finished -> {
                            val mixed = phase.result.mixedColor
                            val topY = (winTop + winH) - totalFillHeight
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.00f to mixed.shade(0.80f),
                                        0.24f to mixed.shift(18, 16, 12),
                                        0.68f to mixed.toComposeColor(),
                                        1.00f to mixed.shade(0.74f)
                                    ),
                                    startX = winLeft,
                                    endX = winLeft + winW
                                ),
                                topLeft = Offset(winLeft, topY),
                                size = Size(winW, totalFillHeight)
                            )
                        }
                        GameplayPhase.Selecting -> {
                            if (totalSum > 0f) {
                                var currentBottom = winTop + winH
                                var drawnLayers = 0
                                palette.forEach { swatch ->
                                    val pct = if (dragId == swatch.id) {
                                        dragPct
                                    } else {
                                        committedEntries[swatch.id]?.toFloat() ?: 0f
                                    }
                                    if (pct > 0.05f) {
                                        val bandH = totalFillHeight * (pct / totalSum)
                                        val topY = (currentBottom - bandH).coerceAtLeast(winTop)
                                        val rgb = swatch.color

                                        // Gradiente cilíndrico iluminado pela esquerda (luz Topo-Esquerda)
                                        val paintBrush = Brush.horizontalGradient(
                                            colorStops = arrayOf(
                                                0.00f to rgb.shade(0.80f),
                                                0.24f to rgb.shift(18, 16, 12),
                                                0.68f to rgb.toComposeColor(),
                                                1.00f to rgb.shade(0.74f)
                                            ),
                                            startX = winLeft,
                                            endX = winLeft + winW
                                        )

                                        val bandPath = Path().apply {
                                            moveTo(winLeft, currentBottom)
                                            lineTo(winLeft, topY + 2f)
                                            quadraticTo(
                                                winLeft + winW * 0.35f, topY - 2f,
                                                winLeft + winW * 0.68f, topY + 1.3f
                                            )
                                            quadraticTo(
                                                winLeft + winW * 0.86f, topY + 2.2f,
                                                winLeft + winW, topY + 0.5f
                                            )
                                            lineTo(winLeft + winW, currentBottom)
                                            close()
                                        }
                                        drawPath(path = bandPath, brush = paintBrush)

                                        if (bandH > 10f) {
                                            val streak = if (rgb.isLight()) {
                                                Color(0x24785F3C)
                                            } else {
                                                Color(0x36FFFAEB)
                                            }
                                            drawLine(
                                                color = streak,
                                                start = Offset(winLeft + 6f, topY + (bandH * 0.36f).coerceAtMost(7f)),
                                                end = Offset(winLeft + winW - 6f, topY + (bandH * 0.42f).coerceAtMost(8f)),
                                                strokeWidth = 2f,
                                                cap = StrokeCap.Round
                                            )
                                        }

                                        if (drawnLayers > 0) {
                                            drawLine(
                                                color = Color(0x33190E05),
                                                start = Offset(winLeft, currentBottom),
                                                end = Offset(winLeft + winW, currentBottom),
                                                strokeWidth = 1f
                                            )
                                        }
                                        currentBottom = topY
                                        drawnLayers++
                                    }
                                }
                            }
                        }
                    }

                    // Sombra interna da borda superior-esquerda da janela recortada
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                if (isDarkTheme) Color(0x6B000000) else Color(0x3D231608),
                                Color.Transparent
                            ),
                            startY = winTop,
                            endY = winTop + winH * 0.14f
                        ),
                        topLeft = Offset(winLeft, winTop),
                        size = Size(winW, winH * 0.14f)
                    )
                }
            }

            // 2) Drawable do tubo de tinta a óleo impressionista
            Image(
                painter = painterResource(id = R.drawable.tube_atelier_oil),
                contentDescription = "Tubo de tinta a óleo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            // 3) Reflexo cilíndrico sutil + marcações de escala (25%, 50%, 75%)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val winLeft = size.width * 0.2568f
                val winTop = size.height * 0.2781f
                val winW = size.width * 0.4825f
                val winH = size.height * 0.3610f

                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0x30191006),
                            0.18f to Color(0x34FFFFFF),
                            0.44f to Color(0x0AFFFFFF),
                            0.76f to Color(0x0A000000),
                            1.00f to Color(0x3A140C05)
                        ),
                        startX = winLeft,
                        endX = winLeft + winW
                    ),
                    topLeft = Offset(winLeft, winTop),
                    size = Size(winW, winH),
                    cornerRadius = CornerRadius(6f, 6f)
                )

                val tickColor = if (isDarkTheme) Color(0x6BEDD59B) else Color(0x7A412D10)
                listOf(0.25f to 6f, 0.50f to 10f, 0.75f to 6f).forEach { (frac, len) ->
                    val y = winTop + winH * frac
                    drawLine(
                        color = tickColor,
                        start = Offset(winLeft + winW - len - 2f, y),
                        end = Offset(winLeft + winW - 2f, y),
                        strokeWidth = 1.4f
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
                .padding(horizontal = 10.dp, vertical = 3.dp)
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
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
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
    isDarkTheme: Boolean,
    onLiveDragUpdate: (String?, Float, Int) -> Unit,
    onCommitSwatchPercent: (String, Int) -> Unit,
    onHitCap: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val fullRangePx = with(density) { 180.dp.toPx() }
    val latestCommitted by rememberUpdatedState(committedEntries)

    val dockShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = 24.dp,
        bottomEnd = 24.dp
    )
    val woodRes = if (isDarkTheme) {
        R.drawable.palette_atelier_wood_dark
    } else {
        R.drawable.palette_atelier_wood_light
    }

    val activeDragId = liveDragSwatchIdProvider()
    val activeDragPct = liveDragIntProvider()
    val activeSwatch = palette.firstOrNull { it.id == activeDragId }
    val liveTotal = palette.sumOf { s ->
        if (activeDragId == s.id) activeDragPct else (committedEntries[s.id] ?: 0)
    }.coerceIn(0, 100)
    val remaining = (100 - liveTotal).coerceAtLeast(0)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isDarkTheme) 12.dp else 7.dp,
                shape = dockShape,
                ambientColor = Color(0x66160B03),
                spotColor = Color(0x88160B03)
            )
            .clip(dockShape)
            .border(
                width = 1.5.dp,
                color = if (isDarkTheme) Color(0x6BD4AD66) else Color(0x8592622A),
                shape = dockShape
            )
    ) {
        // Madeira impressionista do godê (clara no Claro, nogueira no Escuro)
        Image(
            painter = painterResource(id = woodRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )

        // Iluminação unificada vinda do canto superior esquerdo
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        colors = if (isDarkTheme) {
                            listOf(
                                Color(0x29FFEABE),
                                Color(0x241C0F05),
                                Color(0x800C0602)
                            )
                        } else {
                            listOf(
                                Color(0x47FFF8E4),
                                Color(0x0AB9884A),
                                Color(0x3D623C16)
                            )
                        }
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cabeçalho discreto com plaquinhas foscas secundárias
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (isDarkTheme) Color(0x7A140B04) else Color(0x8FFAF2E0),
                    border = BorderStroke(
                        1.dp,
                        if (isDarkTheme) Color(0x2EE2BC6E) else Color(0x3891622A)
                    )
                ) {
                    Text(
                        text = if (activeSwatch != null) {
                            "${activeSwatch.name} · $activeDragPct%"
                        } else {
                            "Arraste ↑ / ↓ na tinta"
                        },
                        color = if (isDarkTheme) Color(0xFFEAD8B8) else Color(0xFF4D3012),
                        fontSize = 10.sp,
                        fontWeight = if (activeSwatch != null) FontWeight.Bold else FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (isDarkTheme) Color(0x94180C04) else Color(0xADFAF0DA),
                    border = BorderStroke(
                        1.dp,
                        if (isDarkTheme) Color(0x52E2BC6E) else Color(0x6191622A)
                    )
                ) {
                    Text(
                        text = if (remaining == 0) "Cheio (100%)" else "Livre: $remaining%",
                        color = if (isDarkTheme) Color(0xFFF1D494) else Color(0xFF4A2E10),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            // Linha de tintas impressionistas (+16% maiores, sem labels, % abaixo sumindo em 0%)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Top
            ) {
                palette.forEachIndexed { index, swatch ->
                    val isBeingDragged = activeDragId == swatch.id
                    val pct = if (isBeingDragged) activeDragPct else (committedEntries[swatch.id] ?: 0)
                    val hasDose = pct > 0
                    val dabScale by animateFloatAsState(
                        targetValue = if (isBeingDragged) 1.10f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "dabScale_${swatch.id}"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = swatch.name }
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

                                        // Arraste para baixo 1.45x mais ágil para zerar a tinta sem encostar na borda do celular
                                        val effectiveDeltaY = if (deltaY < 0f) deltaY * 1.45f else deltaY
                                        val rawFloat = startPct + (effectiveDeltaY / fullRangePx) * 100f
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
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Cavidade escavada + tinta impressionista (60.dp)
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .graphicsLayer {
                                    scaleX = dabScale
                                    scaleY = dabScale
                                    translationY = if (isBeingDragged) -4f else 0f
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            ImpressionistPaintWell(
                                rgb = swatch.color,
                                seedIndex = index,
                                isSelected = isBeingDragged || hasDose,
                                isBeingDragged = isBeingDragged,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (isBeingDragged || hasDose) {
                                Text(
                                    text = "↕",
                                    color = if (swatch.color.isLight()) Color(0xE03D2A10) else Color(0xE8FFF7E8),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        // Porcentagem ABAIXO da tinta (some em 0%, preservando espaço de arraste para baixo)
                        Box(
                            modifier = Modifier
                                .height(19.dp)
                                .alpha(if (hasDose || isBeingDragged) 1f else 0f),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = when {
                                    isBeingDragged -> Color(0xFFC5932F)
                                    isDarkTheme -> Color(0xD9180E05)
                                    else -> Color(0xFF5B3A14)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isBeingDragged -> Color(0xFFFFF1C9)
                                        isDarkTheme -> Color(0x8CEBC67A)
                                        else -> Color(0xFF8C6026)
                                    }
                                ),
                                modifier = Modifier.height(19.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 7.dp)
                                ) {
                                    Text(
                                        text = "$pct%",
                                        color = when {
                                            isBeingDragged -> Color(0xFF1F1305)
                                            isDarkTheme -> Color(0xFFF4DCA1)
                                            else -> Color(0xFFFFF8EA)
                                        },
                                        style = TextStyle(
                                            fontSize = 10.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            lineHeightStyle = LineHeightStyle(
                                                alignment = LineHeightStyle.Alignment.Center,
                                                trim = LineHeightStyle.Trim.Both
                                            )
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImpressionistPaintWell(
    rgb: ColorRgb,
    seedIndex: Int,
    isSelected: Boolean,
    isBeingDragged: Boolean,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val radius = minOf(w, h) * 0.47f
        val center = Offset(w / 2f, h / 2f)

        // 1) Cavidade escavada na madeira com luz unificada do canto superior esquerdo
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDarkTheme) {
                    listOf(Color(0x4D38200C), Color(0x9E120802), Color.Transparent)
                } else {
                    listOf(Color(0x24B08048), Color(0x4D845626), Color.Transparent)
                },
                center = Offset(w * 0.58f, h * 0.60f),
                radius = radius * 1.06f
            ),
            radius = radius,
            center = center
        )

        // Sombra interna no arco superior-esquerdo do buraquinho
        drawArc(
            color = if (isDarkTheme) Color(0xA6080301) else Color(0x5C5C3612),
            startAngle = 145f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(center.x - radius + 2f, center.y - radius + 2f),
            size = Size((radius - 2f) * 2f, (radius - 2f) * 2f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )

        // Reflexo suave no arco inferior-direito da cavidade
        drawArc(
            color = if (isDarkTheme) Color(0x29FFE2B0) else Color(0x70FFF8E4),
            startAngle = 330f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(center.x - radius + 2f, center.y - radius + 2f),
            size = Size((radius - 2f) * 2f, (radius - 2f) * 2f),
            style = Stroke(width = 2.0f, cap = StrokeCap.Round)
        )

        // Halo dourado quando ativa ou sendo arrastada
        if (isSelected) {
            drawCircle(
                color = when {
                    isBeingDragged -> Color(0xFFF5D88A)
                    isDarkTheme -> Color(0xCCE5C474)
                    else -> Color(0xCC7A5214)
                },
                radius = radius,
                center = center,
                style = Stroke(width = (if (isBeingDragged) 2.5.dp else 1.8.dp).toPx())
            )
        }

        // 2) Tinta a óleo impressionista (pinceladas soltas com luz Topo-Esquerda)
        val isLight = rgb.isLight()
        val baseDark = rgb.shade(0.75f)
        val midColor = rgb.toComposeColor()
        val sunlitImpasto = if (isLight) {
            rgb.shift(10, 8, 4)
        } else {
            rgb.shift(34, 28, 18)
        }
        val bristleStreak = if (isLight) {
            Color(0x47827056)
        } else {
            rgb.shift(52, 44, 30)
        }

        val dabR = radius * 0.81f

        // Sombra projetada da gota para baixo-direita
        drawCircle(
            color = Color(0x4A2A1606),
            radius = dabR * 0.96f,
            center = Offset(center.x + 2.5f, center.y + 3.5f)
        )

        // Base orgânica com leve variação por cor
        val tilt = when (seedIndex % 5) {
            0 -> -10f; 1 -> 8f; 2 -> -6f; 3 -> 11f; else -> -8f
        }
        rotate(degrees = tilt, pivot = center) {
            drawOval(
                color = baseDark,
                topLeft = Offset(center.x - dabR * 1.03f, center.y - dabR * 0.94f),
                size = Size(dabR * 2.06f, dabR * 1.90f)
            )
        }

        // Corpo principal da tinta deslocado sutilmente para a luz (topo-esquerda)
        drawOval(
            color = midColor,
            topLeft = Offset(center.x - dabR * 0.96f, center.y - dabR * 0.94f),
            size = Size(dabR * 1.88f, dabR * 1.82f)
        )

        // Pincelada iluminada no arco superior-esquerdo (impasto fosco/acetinado)
        val highlightPath = Path().apply {
            moveTo(center.x - dabR * 0.68f, center.y + dabR * 0.05f)
            quadraticTo(
                center.x - dabR * 0.45f, center.y - dabR * 0.68f,
                center.x + dabR * 0.48f, center.y - dabR * 0.48f
            )
        }
        drawPath(
            path = highlightPath,
            color = sunlitImpasto.copy(alpha = 0.90f),
            style = Stroke(width = dabR * 0.34f, cap = StrokeCap.Round)
        )

        // Pincelada intermediária cruzada
        val midStrokePath = Path().apply {
            moveTo(center.x - dabR * 0.50f, center.y + dabR * 0.34f)
            quadraticTo(
                center.x + dabR * 0.02f, center.y + dabR * 0.02f,
                center.x + dabR * 0.58f, center.y + dabR * 0.16f
            )
        }
        drawPath(
            path = midStrokePath,
            color = sunlitImpasto.copy(alpha = 0.50f),
            style = Stroke(width = dabR * 0.16f, cap = StrokeCap.Round)
        )

        // Vinco sombreado no arco inferior-direito
        val shadowCreasePath = Path().apply {
            moveTo(center.x - dabR * 0.28f, center.y + dabR * 0.68f)
            quadraticTo(
                center.x + dabR * 0.44f, center.y + dabR * 0.72f,
                center.x + dabR * 0.72f, center.y + dabR * 0.08f
            )
        }
        drawPath(
            path = shadowCreasePath,
            color = baseDark.copy(alpha = 0.80f),
            style = Stroke(width = dabR * 0.18f, cap = StrokeCap.Round)
        )

        // Ranhura fina de cerda no topo-esquerdo
        val bristlePath = Path().apply {
            moveTo(center.x - dabR * 0.52f, center.y - dabR * 0.18f)
            quadraticTo(
                center.x - dabR * 0.22f, center.y - dabR * 0.58f,
                center.x + dabR * 0.30f, center.y - dabR * 0.52f
            )
        }
        drawPath(
            path = bristlePath,
            color = bristleStreak.copy(alpha = 0.58f),
            style = Stroke(width = dabR * 0.09f, cap = StrokeCap.Round)
        )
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