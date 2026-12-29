package com.danielsouza.guessthecolor.gameplay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielsouza.guessthecolor.core.domain.model.ColorRgb
import com.danielsouza.guessthecolor.core.domain.model.ColorSwatch
import com.danielsouza.guessthecolor.core.domain.model.TargetShape
import kotlin.math.roundToInt

private fun ColorRgb.toComposeColor(): Color = Color(r, g, b)

private fun ColorRgb.isLight(): Boolean = (0.299 * r + 0.587 * g + 0.114 * b) > 170

@Composable
fun GameplayScreen(
    controller: GameplayController,
    onBackToMenu: () -> Unit
) {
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
            .background(Color(0xFFF7F9FC))
            .systemBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. TOP HUD
            TopHud(
                levelNumber = round.levelNumber,
                totalRounds = state.totalRounds,
                remainingSeconds = state.remainingSeconds,
                timeLimitSeconds = round.modeConfig.timeLimitSeconds,
                potentialMaxScore = state.potentialMaxScore,
                onBackToMenu = onBackToMenu,
                onClearTube = { controller.clearTube() }
            )

            // 2. CENTER STAGE (Target Object + Slender Paint Tube)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Target Object
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "COR ALVO",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = Color(0xFF94A3B8)
                    )
                    Spacer(Modifier.height(10.dp))
                    TargetShapeBox(shape = round.shape, color = round.targetColor.toComposeColor())
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = round.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF475569)
                    )
                }

                // Status Pill
                val statusText = when (state.phase) {
                    is GameplayPhase.Selecting -> "Mistura oculta até confirmar"
                    is GameplayPhase.Mixing -> "Misturando cores..."
                    is GameplayPhase.Finished -> "Mistura revelada!"
                }
                Surface(
                    color = Color(0xFFE2E8F0),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = statusText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF475569)
                    )
                }

                // Slender Paint Tube (74dp x 176dp)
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
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B)
                    )
                }
            }

            // 3. BOTTOM 7-COLUMN ALIGNED DOCK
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
                onCancelDrag = { controller.cancelDrag() },
                onConfirmMix = { controller.confirmMix() }
            )
        }

        // FLOATING VERTICAL VOLUME-STYLE SLIDER OVERLAY (Visible while dragging)
        if (state.isDragging) {
            VerticalSliderPopup(
                swatch = selectedSwatch,
                percent = state.draftPercent,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 68.dp, bottom = 116.dp)
            )
        }

        // RESULT SHEET OVERLAY
        val finishedPhase = state.phase as? GameplayPhase.Finished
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
    Surface(color = Color.White, tonalElevation = 0.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmallCircleButton("‹", onClick = onBackToMenu)
                    Surface(color = Color(0xFF0F172A), shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = "FASE $levelNumber / $totalRounds",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("PTS MÁX", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                        Text(
                            text = "%,d".format(potentialMaxScore).replace(',', '.'),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                    }
                    SmallCircleButton("↺", onClick = onClearTube)
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val progress = (remainingSeconds.toFloat() / timeLimitSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
                val barColor = when {
                    remainingSeconds <= 5 -> Color(0xFFEF4444)
                    remainingSeconds <= 15 -> Color(0xFFF59E0B)
                    else -> Color(0xFF10B981)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFE2E8F0))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .clip(RoundedCornerShape(999.dp))
                            .background(barColor)
                    )
                }
                Text(
                    text = "${remainingSeconds}s",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A),
                    modifier = Modifier.width(30.dp),
                    textAlign = TextAlign.End
                )
            }
        }
    }
    HorizontalDivider(color = Color(0xFFE2E8F0))
}

@Composable
private fun SmallCircleButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(0xFFF1F5F9))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
    }
}

@Composable
private fun TargetShapeBox(shape: TargetShape, color: Color) {
    Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
        when (shape) {
            TargetShape.SQUIRCLE -> Box(
                Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(color)
                    .border(1.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
            )
            TargetShape.CIRCLE -> Box(
                Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
            )
            TargetShape.DIAMOND -> Box(
                Modifier
                    .size(86.dp)
                    .rotate(45f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(color)
                    .border(1.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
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
    val tubeShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 37.dp, bottomEnd = 37.dp)
    val totalSum = entries.values.sum()

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // Flared Tube Lip
        Box(
            modifier = Modifier
                .width(88.dp)
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF2D3138))
        )

        // Tube Body (74dp x 176dp)
        Box(
            modifier = Modifier
                .offset(y = (-2).dp)
                .width(74.dp)
                .height(176.dp)
                .clip(tubeShape)
                .background(Color.White)
                .border(3.5.dp, Color(0xFF2D3138), tubeShape)
        ) {
            when (phase) {
                is GameplayPhase.Mixing -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.82f)
                            .background(phase.previewMixedColor.toComposeColor())
                    )
                }
                is GameplayPhase.Finished -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.82f)
                            .background(phase.result.mixedColor.toComposeColor())
                    )
                }
                GameplayPhase.Selecting -> {
                    if (totalSum == 0) {
                        Text(
                            text = "Arraste ↑\npara dosar",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center,
                            lineHeight = 14.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        val active = palette.filter { (entries[it.id] ?: 0) > 0 }
                        val fillFraction = ((totalSum.toFloat() / (active.size * 100f)) * 0.75f + 0.20f)
                            .coerceIn(0.30f, 0.92f)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(fillFraction)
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
                                    if (weight * fillFraction >= 0.13f) {
                                        Text(
                                            text = "$pct%",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (swatch.color.isLight()) Color(0xFF1A1C1E) else Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Subtle graduation ticks on right inner wall
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(top = 24.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Box(Modifier.width(10.dp).height(2.dp).background(Color(0x381A1C1E)))
                Box(Modifier.width(6.dp).height(2.dp).background(Color(0x381A1C1E)))
                Box(Modifier.width(10.dp).height(2.dp).background(Color(0x381A1C1E)))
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
    onCancelDrag: () -> Unit,
    onConfirmMix: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val fullRangePx = with(density) { 200.dp.toPx() }

    val committed = entries[selectedSwatch.id] ?: 0
    val shownPercent = if (isDragging) draftPercent else committed

    Surface(color = Color.White, shadowElevation = 4.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Selecionada: ${selectedSwatch.name} ($shownPercent%)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF334155)
                )
                Text(
                    text = "Segure e arraste ↑↓ (1%)",
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Unified 7-Column Aligned Row (5 Swatches + Divider + Dose + Mix)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                palette.forEach { swatch ->
                    val pct = entries[swatch.id] ?: 0
                    val isSelected = swatch.id == selectedSwatch.id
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
                                    .size(if (isSelected) 42.dp else 36.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isSelected) Modifier.border(2.5.dp, Color(0xFF0F172A), CircleShape).padding(3.dp)
                                        else Modifier
                                    )
                                    .clip(CircleShape)
                                    .background(swatch.color.toComposeColor())
                                    .border(
                                        1.dp,
                                        if (swatch.id == "white") Color(0xFFCBD5E1) else Color.Black.copy(alpha = 0.1f),
                                        CircleShape
                                    )
                                    .clickable { onSelectSwatch(swatch.id) }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .height(18.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (pct > 0) Color(0xFF0F172A) else Color.Transparent)
                                .padding(horizontal = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$pct%",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (pct > 0) Color.White else Color(0xFF94A3B8)
                            )
                        }
                    }
                }

                // Vertical Divider aligned to button box
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .height(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.width(1.dp).height(32.dp).background(Color(0xFFE2E8F0)))
                }

                // Slot 6: Vertical Dosage Slider Trigger
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val latestStartVal by rememberUpdatedState(committed)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(selectedSwatch.color.toComposeColor())
                            .border(1.dp, Color.Black.copy(alpha = 0.15f), RoundedCornerShape(13.dp))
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
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            break
                                        }
                                        val deltaY = startY - change.position.y
                                        val deltaPct = ((deltaY / fullRangePx) * 100f).roundToInt()
                                        val nextPct = (startPercent + deltaPct).coerceIn(0, 100)
                                        onUpdateDrag(nextPct)
                                        val step = nextPct / 5
                                        if (step != lastHapticStep || nextPct == 0 || nextPct == 100) {
                                            lastHapticStep = step
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        change.consume()
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val fg = if (selectedSwatch.color.isLight()) Color(0xFF0F172A) else Color.White
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("▲", fontSize = 9.sp, color = fg, lineHeight = 9.sp)
                            Text("$shownPercent%", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = fg)
                        }
                    }
                    Box(Modifier.height(18.dp), contentAlignment = Alignment.Center) {
                        Text("DOSAR", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                    }
                }

                // Slot 7: Confirm / Mix Button
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (canConfirm) Color(0xFF0F172A) else Color(0xFFE2E8F0))
                            .clickable(enabled = canConfirm, onClick = onConfirmMix),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✓",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (canConfirm) Color.White else Color(0xFF94A3B8)
                        )
                    }
                    Box(Modifier.height(18.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "MIX",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canConfirm) Color(0xFF0F172A) else Color(0xFF94A3B8)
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
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Floating numeric readout pill offset to the LEFT so thumb never obscures it
        Surface(
            color = Color(0xFF0F172A),
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(swatch.color.toComposeColor())
                        .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                )
                Text(
                    text = "$percent%",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Vertical volume-style track
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(26.dp),
            shadowElevation = 10.dp,
            modifier = Modifier
                .width(50.dp)
                .height(210.dp)
                .border(2.dp, Color(0xFFD5DCE6), RoundedCornerShape(26.dp))
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(percent / 100f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (swatch.id == "white") Color(0xFFE2E8F0) else swatch.color.toComposeColor())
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
    val res = phase.result
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f)),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Surface(
                            color = if (res.passed) Color(0xFFD1FAE5) else Color(0xFFFFE4E6),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = when {
                                    res.passed -> "APROVADO (≥ 70%)"
                                    phase.timedOutEmpty -> "TEMPO ESGOTADO"
                                    else -> "ABAIXO DE 70%"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (res.passed) Color(0xFF065F46) else Color(0xFF9F1239),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = when {
                                res.passed && res.accuracyPercent >= 95.0 -> "Mistura Perfeita!"
                                res.passed -> "Fase Concluída!"
                                phase.timedOutEmpty -> "Tubinho Vazio!"
                                else -> "Quase lá!"
                            },
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("PRECISÃO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                        Text(
                            text = "${"%.1f".format(res.accuracyPercent)}%",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Side-by-side Flat Color Comparison
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(targetColor.toComposeColor())
                            .padding(10.dp),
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
                            .padding(10.dp),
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
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Pontuação Final", fontSize = 12.sp, color = Color(0xFF475569))
                            Text(
                                text = "${"%,d".format(res.score).replace(',', '.')} pts",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (res.passed) {
                                "Precisão ${"%.1f".format(res.accuracyPercent)}% × Bônus de tempo (${res.remainingSeconds}s restantes)"
                            } else {
                                "Chegue a pelo menos 70% de precisão para avançar."
                            },
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF1F5F9),
                            contentColor = Color(0xFF0F172A)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Tentar Novamente", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Button(
                        onClick = onNext,
                        enabled = res.passed && hasNextLevel,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0F172A),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Próxima Fase", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                        color = Color(0xFF64748B)
                    )
                }
            }
        }
    }
}