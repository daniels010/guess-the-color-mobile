package com.danielsouza.guessthecolor.gameplay

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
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
import com.danielsouza.guessthecolor.ui.theme.GameTheme
import kotlin.math.roundToInt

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

        val durationMs = if (isCommit) 14L else 8L
        val amplitude = if (isCommit) 60 else 32 // Bem suave (escala 1..255)
        vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
    } catch (_: Exception) {
        // Ignora silenciosamente se o aparelho não suportar controle de amplitude
    }
}

@Composable
fun GameplayScreen(
    controller: GameplayController,
    onBackToMenu: () -> Unit
) {
    val colors = GameTheme.colors
    val state by controller.uiState.collectAsState()
    val round = state.round ?: return
    val palette = round.modeConfig.palette
    val selectedSwatch = palette.firstOrNull { it.id == state.selectedSwatchId } ?: palette.first()

    val shakeOffset = remember { Animatable(0f) }
    val shakeRotation = remember { Animatable(0f) }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. TOP HUD (Material 3 tonal, sem linhas divisórias duras)
            TopHud(
                levelNumber = round.levelNumber,
                totalRounds = state.totalRounds,
                remainingSeconds = state.remainingSeconds,
                timeLimitSeconds = round.modeConfig.timeLimitSeconds,
                potentialMaxScore = state.potentialMaxScore,
                onBackToMenu = onBackToMenu,
                onClearTube = { controller.clearTube() }
            )

            // 2. CENTER STAGE (Objeto Alvo + Tubinho Esguio Animado)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "COR ALVO",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp,
                        color = colors.textMuted
                    )
                    Spacer(Modifier.height(10.dp))
                    TargetShapeBox(shape = round.shape, color = round.targetColor.toComposeColor())
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = round.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary
                    )
                }

                val statusText = when (state.phase) {
                    is GameplayPhase.Selecting -> "Mistura oculta até confirmar"
                    is GameplayPhase.Mixing -> "Misturando cores..."
                    is GameplayPhase.Finished -> "Mistura revelada!"
                }
                Surface(
                    color = colors.statusPillBg,
                    shape = CircleShape
                ) {
                    Text(
                        text = statusText,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PaintTube(
                        palette = palette,
                        entries = state.entries,
                        phase = state.phase,
                        modifier = Modifier.graphicsLayer {
                            translationX = shakeOffset.value
                            rotationZ = shakeRotation.value
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    val activeEntries = palette.filter { (state.entries[it.id] ?: 0) > 0 }
                    val summaryText = if (activeEntries.isEmpty()) {
                        "0 cores no tubinho"
                    } else {
                        activeEntries.joinToString(" · ") { "${it.name.take(3)} ${state.entries[it.id]}%" }
                    }
                    Text(
                        text = summaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary
                    )
                }
            }

            // 3. BOTTOM 7-COLUMN ALIGNED DOCK (Material 3 Expressive)
            BottomControlsDock(
                palette = palette,
                selectedSwatch = selectedSwatch,
                entries = state.entries,
                isDragging = state.isDragging,
                draftPercent = state.draftPercent,
                canConfirm = state.canConfirm,
                onSelectSwatch = { controller.selectSwatch(it) },
                onStartDrag = { controller.startDrag() },
                onUpdateDrag = { controller.updateDragPercent(it) },
                onCommitDrag = { controller.commitDrag() },
                onConfirmMix = { controller.confirmMix() }
            )
        }

        // FLOATING VERTICAL VOLUME-STYLE SLIDER (com AnimatedVisibility suave)
        AnimatedVisibility(
            visible = state.isDragging,
            enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.92f, animationSpec = tween(160)),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.92f, animationSpec = tween(140)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 66.dp, bottom = 122.dp)
        ) {
            VerticalSliderPopup(
                swatch = selectedSwatch,
                percent = state.draftPercent
            )
        }

        // RESULT BOTTOM SHEET (Fundo escurece com fade + Card desliza de baixo com mola)
        val finishedPhase = state.phase as? GameplayPhase.Finished
        AnimatedVisibility(
            visible = finishedPhase != null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f))
            )
        }

        AnimatedVisibility(
            visible = finishedPhase != null,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
            ) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            if (finishedPhase != null) {
                ResultOverlaySheet(
                    targetColor = round.targetColor,
                    phase = finishedPhase,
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
private fun TopHud(
    levelNumber: Int,
    totalRounds: Int,
    remainingSeconds: Int,
    timeLimitSeconds: Int,
    potentialMaxScore: Int,
    onBackToMenu: () -> Unit,
    onClearTube: () -> Unit
) {
    val colors = GameTheme.colors
    val targetProgress = (remainingSeconds.toFloat() / timeLimitSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 900, easing = LinearEasing),
        label = "timer_progress"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalIconButton(
                    onClick = onBackToMenu,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colors.surfaceVariant,
                        contentColor = colors.textPrimary
                    ),
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar ao menu",
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(color = colors.primaryAction, shape = CircleShape) {
                    Text(
                        text = "Fase $levelNumber / $totalRounds",
                        color = colors.onPrimaryAction,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("PTS MÁX", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = colors.textMuted)
                    Text(
                        text = "%,d".format(potentialMaxScore).replace(',', '.'),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
                FilledTonalIconButton(
                    onClick = onClearTube,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colors.surfaceVariant,
                        contentColor = colors.textPrimary
                    ),
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Limpar tubinho",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val barColor = when {
                remainingSeconds <= 5 -> Color(0xFFEF4444)
                remainingSeconds <= 15 -> Color(0xFFF59E0B)
                else -> Color(0xFF10B981)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant)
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
                text = "${remainingSeconds}s",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                modifier = Modifier.width(34.dp),
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun TargetShapeBox(shape: TargetShape, color: Color) {
    Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
        when (shape) {
            TargetShape.SQUIRCLE -> Box(
                Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(color)
            )
            TargetShape.CIRCLE -> Box(
                Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            TargetShape.DIAMOND -> Box(
                Modifier
                    .size(86.dp)
                    .rotate(45f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(color)
            )
            TargetShape.HEXAGON -> Canvas(Modifier.size(118.dp)) {
                val w = size.width
                val h = size.height
                val path = Path().apply {
                    moveTo(w * 0.5f, 0f)
                    lineTo(w * 0.95f, h * 0.25f)
                    lineTo(w * 0.95f, h * 0.75f)
                    lineTo(w * 0.5f, h)
                    lineTo(w * 0.05f, h * 0.75f)
                    lineTo(w * 0.05f, h * 0.25f)
                    close()
                }
                drawPath(path, color = color)
            }
        }
    }
}

@Composable
private fun PaintTube(
    palette: List<ColorSwatch>,
    entries: Map<String, Int>,
    phase: GameplayPhase,
    modifier: Modifier = Modifier
) {
    val colors = GameTheme.colors
    val tubeShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 37.dp, bottomEnd = 37.dp)
    val totalSum = entries.values.sum()
    val active = palette.filter { (entries[it.id] ?: 0) > 0 }

    val targetFill = when {
        phase is GameplayPhase.Mixing || phase is GameplayPhase.Finished -> 0.82f
        totalSum == 0 -> 0f
        else -> ((totalSum.toFloat() / (active.size * 100f)) * 0.75f + 0.20f).coerceIn(0.30f, 0.92f)
    }
    val animatedFill by animateFloatAsState(
        targetValue = targetFill,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "tube_fill"
    )

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(88.dp)
                .height(7.dp)
                .clip(CircleShape)
                .background(colors.tubeOutline)
        )

        Box(
            modifier = Modifier
                .offset(y = (-2).dp)
                .width(74.dp)
                .height(176.dp)
                .clip(tubeShape)
                .background(colors.tubeBackground)
                .border(3.5.dp, colors.tubeOutline, tubeShape)
        ) {
            when (phase) {
                is GameplayPhase.Mixing -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(animatedFill)
                            .background(phase.previewMixedColor.toComposeColor())
                    )
                }
                is GameplayPhase.Finished -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(animatedFill)
                            .background(phase.result.mixedColor.toComposeColor())
                    )
                }
                GameplayPhase.Selecting -> {
                    if (totalSum == 0) {
                        Text(
                            text = "Arraste ↑\npara dosar",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center,
                            lineHeight = 14.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(animatedFill.coerceAtLeast(0.01f))
                        ) {
                            active.reversed().forEach { swatch ->
                                val pct = entries[swatch.id] ?: 0
                                val weight = (pct.toFloat() / totalSum).coerceAtLeast(0.01f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(weight)
                                        .background(swatch.color.toComposeColor()),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (weight * animatedFill >= 0.13f) {
                                        Text(
                                            text = "$pct%",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (swatch.color.isLight()) Color(0xFF1A1C1E) else Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val tickColor = colors.tubeOutline.copy(alpha = 0.28f)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(top = 24.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Box(Modifier.width(10.dp).height(2.dp).background(tickColor))
                Box(Modifier.width(6.dp).height(2.dp).background(tickColor))
                Box(Modifier.width(10.dp).height(2.dp).background(tickColor))
            }
        }
    }
}

@Composable
private fun BottomControlsDock(
    palette: List<ColorSwatch>,
    selectedSwatch: ColorSwatch,
    entries: Map<String, Int>,
    isDragging: Boolean,
    draftPercent: Int,
    canConfirm: Boolean,
    onSelectSwatch: (String) -> Unit,
    onStartDrag: () -> Unit,
    onUpdateDrag: (Int) -> Unit,
    onCommitDrag: () -> Unit,
    onConfirmMix: () -> Unit
) {
    val colors = GameTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val fullRangePx = with(density) { 200.dp.toPx() }

    val committed = entries[selectedSwatch.id] ?: 0
    val shownPercent = if (isDragging) draftPercent else committed

    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selectedSwatch.name} · $shownPercent%",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = "Segure e arraste ↑↓",
                    fontSize = 11.sp,
                    color = colors.textMuted
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                palette.forEach { swatch ->
                    val pct = entries[swatch.id] ?: 0
                    val isSelected = swatch.id == selectedSwatch.id
                    val animatedSize by animateDpAsState(
                        targetValue = if (isSelected) 42.dp else 36.dp,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                        label = "swatch_size"
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(animatedSize)
                                    .clip(CircleShape)
                                    .then(
                                        if (isSelected) Modifier.border(2.5.dp, colors.primaryAction, CircleShape).padding(3.dp)
                                        else Modifier
                                    )
                                    .clip(CircleShape)
                                    .background(swatch.color.toComposeColor())
                                    .border(1.dp, colors.border, CircleShape)
                                    .clickable { onSelectSwatch(swatch.id) }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .height(18.dp)
                                .clip(CircleShape)
                                .background(if (pct > 0) colors.primaryAction else Color.Transparent)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$pct%",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (pct > 0) colors.onPrimaryAction else colors.textMuted
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.width(8.dp).height(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.width(1.dp).height(28.dp).background(colors.border))
                }

                // Slot 6: Dosar (Vertical Slider com vibração suave de 5 em 5%)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val latestStartVal by rememberUpdatedState(committed)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(selectedSwatch.color.toComposeColor())
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                            .pointerInput(selectedSwatch.id) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startY = down.position.y
                                    val startPercent = latestStartVal
                                    var lastHapticStep = startPercent / 5
                                    onStartDrag()

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull() ?: break
                                        if (!change.pressed) {
                                            onCommitDrag()
                                            performSoftTick(context, isCommit = true)
                                            break
                                        }
                                        val deltaY = startY - change.position.y
                                        val deltaPct = ((deltaY / fullRangePx) * 100f).roundToInt()
                                        val nextPct = (startPercent + deltaPct).coerceIn(0, 100)
                                        onUpdateDrag(nextPct)
                                        val step = nextPct / 5
                                        if (step != lastHapticStep || nextPct == 0 || nextPct == 100) {
                                            lastHapticStep = step
                                            performSoftTick(context, isCommit = false)
                                        }
                                        change.consume()
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val fg = if (selectedSwatch.color.isLight()) Color(0xFF0F172A) else Color.White
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Arrastar para cima",
                                tint = fg,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$shownPercent%",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = fg,
                                lineHeight = 10.sp
                            )
                        }
                    }
                    Box(Modifier.height(18.dp), contentAlignment = Alignment.Center) {
                        Text("DOSAR", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
                    }
                }

                // Slot 7: Confirmar / Mix
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onConfirmMix,
                        enabled = canConfirm,
                        color = if (canConfirm) colors.primaryAction else colors.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Misturar",
                                tint = if (canConfirm) colors.onPrimaryAction else colors.textMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Box(Modifier.height(18.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "MIX",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (canConfirm) colors.textPrimary else colors.textMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalSliderPopup(
    swatch: ColorSwatch,
    percent: Int,
    modifier: Modifier = Modifier
) {
    val colors = GameTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = colors.primaryAction,
            shape = CircleShape,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(swatch.color.toComposeColor())
                        .border(1.dp, colors.border, CircleShape)
                )
                Text(
                    text = "$percent%",
                    color = colors.onPrimaryAction,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Surface(
            color = colors.surface,
            shape = CircleShape,
            shadowElevation = 8.dp,
            modifier = Modifier
                .width(50.dp)
                .height(210.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(percent / 100f)
                        .clip(CircleShape)
                        .background(if (swatch.id == "white") Color(0xFFCBD5E1) else swatch.color.toComposeColor())
                )
            }
        }
    }
}

@Composable
private fun ResultOverlaySheet(
    targetColor: ColorRgb,
    phase: GameplayPhase.Finished,
    hasNextLevel: Boolean,
    onRetry: () -> Unit,
    onNext: () -> Unit,
    onBackToMenu: () -> Unit
) {
    val colors = GameTheme.colors
    val res = phase.result

    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Surface(
                        color = if (res.passed) Color(0x2210B981) else Color(0x22EF4444),
                        shape = CircleShape
                    ) {
                        Text(
                            text = when {
                                res.passed -> "Aprovado · ≥ 70%"
                                phase.timedOutEmpty -> "Tempo esgotado"
                                else -> "Abaixo de 70%"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (res.passed) Color(0xFF10B981) else Color(0xFFEF4444),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when {
                            res.passed && res.accuracyPercent >= 95.0 -> "Mistura Perfeita!"
                            res.passed -> "Fase Concluída!"
                            phase.timedOutEmpty -> "Tubinho Vazio!"
                            else -> "Quase lá!"
                        },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("PRECISÃO", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = colors.textMuted)
                    Text(
                        text = "${"%.1f".format(res.accuracyPercent)}%",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(targetColor.toComposeColor())
                        .padding(12.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Text(
                        text = "COR ALVO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (targetColor.isLight()) Color(0xFF0F172A) else Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(res.mixedColor.toComposeColor())
                        .padding(12.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Text(
                        text = "SUA MISTURA",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (res.mixedColor.isLight()) Color(0xFF0F172A) else Color.White
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Surface(
                color = colors.surfaceVariant,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pontuação Final", fontSize = 13.sp, color = colors.textSecondary)
                        Text(
                            text = "${"%,d".format(res.score).replace(',', '.')} pts",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (res.passed) {
                            "Precisão ${"%.1f".format(res.accuracyPercent)}% × Bônus de tempo (${res.remainingSeconds}s restantes)"
                        } else {
                            "Chegue a pelo menos 70% de precisão para avançar."
                        },
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = onRetry,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.surfaceVariant,
                        contentColor = colors.textPrimary
                    ),
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Tentar de novo", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                Button(
                    onClick = onNext,
                    enabled = res.passed && hasNextLevel,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAction,
                        contentColor = colors.onPrimaryAction
                    ),
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Próxima Fase", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }

            Spacer(Modifier.height(8.dp))

            TextButton(
                onClick = onBackToMenu,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Voltar ao Menu",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
            }
        }
    }
}