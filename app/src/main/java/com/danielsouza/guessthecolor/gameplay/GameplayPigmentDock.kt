package com.danielsouza.guessthecolor.gameplay

import androidx.compose.runtime.getValue
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielsouza.guessthecolor.R
import com.danielsouza.guessthecolor.core.domain.model.ColorRgb
import com.danielsouza.guessthecolor.core.domain.model.ColorSwatch
import kotlin.math.abs
import kotlin.math.roundToInt

internal fun ColorRgb.toComposeColor(): Color = Color(r, g, b)

internal fun ColorRgb.isLight(): Boolean = (0.299 * r + 0.587 * g + 0.114 * b) > 170

internal fun ColorRgb.shift(dr: Int, dg: Int, db: Int): Color = Color(
    red = (r + dr).coerceIn(0, 255),
    green = (g + dg).coerceIn(0, 255),
    blue = (b + db).coerceIn(0, 255)
)

internal fun ColorRgb.shade(factor: Float): Color = Color(
    red = (r * factor).roundToInt().coerceIn(0, 255),
    green = (g * factor).roundToInt().coerceIn(0, 255),
    blue = (b * factor).roundToInt().coerceIn(0, 255)
)

internal fun performSoftTick(context: Context, isCommit: Boolean = false) {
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
internal fun AtelierPigmentDock(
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
                .padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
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
                            "Toque (+5%) ou arraste ↑ / ↓"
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
                        Box(
                            modifier = Modifier
                                .size(58.dp)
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

        drawArc(
            color = if (isDarkTheme) Color(0xA6080301) else Color(0x5C5C3612),
            startAngle = 145f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(center.x - radius + 2f, center.y - radius + 2f),
            size = Size((radius - 2f) * 2f, (radius - 2f) * 2f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )

        drawArc(
            color = if (isDarkTheme) Color(0x29FFE2B0) else Color(0x70FFF8E4),
            startAngle = 330f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(center.x - radius + 2f, center.y - radius + 2f),
            size = Size((radius - 2f) * 2f, (radius - 2f) * 2f),
            style = Stroke(width = 2.0f, cap = StrokeCap.Round)
        )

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

        drawCircle(
            color = Color(0x4A2A1606),
            radius = dabR * 0.96f,
            center = Offset(center.x + 2.5f, center.y + 3.5f)
        )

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

        drawOval(
            color = midColor,
            topLeft = Offset(center.x - dabR * 0.96f, center.y - dabR * 0.94f),
            size = Size(dabR * 1.88f, dabR * 1.82f)
        )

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
