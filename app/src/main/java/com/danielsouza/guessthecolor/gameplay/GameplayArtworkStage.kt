package com.danielsouza.guessthecolor.gameplay

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielsouza.guessthecolor.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// Geometria calibrada do drawable loupe_atelier_brass.png (640x661)
private const val LOUPE_ASPECT = 640f / 661f
private const val LOUPE_LENS_CX = 0.3837f
private const val LOUPE_LENS_CY = 0.3716f
private const val LOUPE_LENS_R = 0.3267f

@Composable
internal fun ArtworkLoupeStage(
    drawableRes: Int,
    artworkTitle: String,
    targetColor: Color,
    normX: Float,
    normY: Float,
    holdInitialScan: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPeeking by remember { mutableStateOf(false) }

    val scanX = remember { Animatable(0.24f) }
    val scanY = remember { Animatable(0.28f) }
    val introProgress = remember { Animatable(1f) }
    val lockPulse = remember { Animatable(0f) }
    var isScanning by remember { mutableStateOf(true) }

    val clampedTargetX = normX.coerceIn(0.12f, 0.88f)
    val clampedTargetY = normY.coerceIn(0.12f, 0.88f)

    LaunchedEffect(drawableRes, clampedTargetX, clampedTargetY, holdInitialScan) {
        if (holdInitialScan) {
            isScanning = true
            introProgress.snapTo(1f)
            lockPulse.snapTo(0f)
            return@LaunchedEffect
        }
        isScanning = true
        introProgress.snapTo(1f)
        lockPulse.snapTo(0f)

        val wp1X = if (clampedTargetX > 0.5f) 0.24f else 0.74f
        val wp1Y = if (clampedTargetY > 0.5f) 0.26f else 0.72f
        val wp2X = if (clampedTargetX > 0.5f) 0.62f else 0.36f
        val wp2Y = if (clampedTargetY > 0.5f) 0.74f else 0.28f

        scanX.snapTo(wp1X)
        scanY.snapTo(wp1Y)

        val leg1 = launch {
            scanX.animateTo(wp2X, tween(580, easing = FastOutSlowInEasing))
        }
        val leg1Y = launch {
            scanY.animateTo(wp2Y, tween(580, easing = FastOutSlowInEasing))
        }
        leg1.join(); leg1Y.join()

        val leg2 = launch {
            scanX.animateTo(clampedTargetX, tween(640, easing = FastOutSlowInEasing))
        }
        val leg2Y = launch {
            scanY.animateTo(clampedTargetY, tween(640, easing = FastOutSlowInEasing))
        }
        leg2.join(); leg2Y.join()

        performSoftTick(context, isCommit = false)
        lockPulse.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        delay(340L)
        isScanning = false

        introProgress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = 620,
                easing = FastOutSlowInEasing
            )
        )
    }

    val manualPeek by animateFloatAsState(
        targetValue = if (isPeeking) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "loupe_peek"
    )
    val peekProgress = maxOf(manualPeek, introProgress.value)

    BoxWithConstraints(
        modifier = modifier
            .background(Color(0xFFFAF6EE))
            .padding(5.dp)
            .clipToBounds()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPeeking = true
                    while (true) {
                        val ev = awaitPointerEvent()
                        if (ev.changes.none { it.pressed }) {
                            isPeeking = false
                            break
                        }
                    }
                }
            }
    ) {
        val density = LocalDensity.current
        val boxW = with(density) { maxWidth.toPx() }
        val boxH = with(density) { maxHeight.toPx() }
        val minSide = minOf(boxW, boxH)

        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = artworkTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(2.dp))
        )

        val veilAlpha = (1f - peekProgress) * 0.24f
        if (veilAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = veilAlpha))
            )
        }

        val showReticle = (!isScanning && peekProgress > 0.15f) || (isScanning && lockPulse.value > 0.02f)
        if (showReticle) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val px = clampedTargetX * size.width
                val py = clampedTargetY * size.height
                val reticleAlpha = if (isScanning) {
                    lockPulse.value.coerceIn(0f, 1f)
                } else {
                    ((peekProgress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                }
                val pulseExtra = if (isScanning) (1f - lockPulse.value) * 8.dp.toPx() else 0f
                drawCircle(
                    color = Color(0xFFF5D88A).copy(alpha = 0.95f * reticleAlpha),
                    radius = 7.dp.toPx() + pulseExtra,
                    center = Offset(px, py),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFF231708).copy(alpha = 0.78f * reticleAlpha),
                    radius = 9.dp.toPx() + pulseExtra,
                    center = Offset(px, py),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // Lupa dimensionada pelo menor lado (funciona igual em quadros horizontais e verticais)
        val parkedLoupeW = minSide * 0.88f
        val peekLoupeW = minSide * 0.44f
        val loupeW = parkedLoupeW + (peekLoupeW - parkedLoupeW) * peekProgress
        val loupeH = loupeW / LOUPE_ASPECT

        val parkedCenterX = boxW * 0.48f
        val parkedCenterY = boxH * 0.48f

        val activeSpotX = if (isScanning) scanX.value * boxW else clampedTargetX * boxW
        val activeSpotY = if (isScanning) scanY.value * boxH else clampedTargetY * boxH

        val curLensCenterX = parkedCenterX + (activeSpotX - parkedCenterX) * peekProgress
        val curLensCenterY = parkedCenterY + (activeSpotY - parkedCenterY) * peekProgress

        val loupeLeft = curLensCenterX - loupeW * LOUPE_LENS_CX
        val loupeTop = curLensCenterY - loupeH * LOUPE_LENS_CY

        val loupeWDp = with(density) { loupeW.toDp() }
        val loupeHDp = with(density) { loupeH.toDp() }

        Box(
            modifier = Modifier
                .offset { IntOffset(loupeLeft.roundToInt(), loupeTop.roundToInt()) }
                .size(width = loupeWDp, height = loupeHDp)
        ) {
            val fillAlpha = (1f - peekProgress * 1.15f).coerceIn(0f, 1f)
            if (fillAlpha > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * LOUPE_LENS_CX
                    val cy = size.height * LOUPE_LENS_CY
                    val lensR = size.width * (LOUPE_LENS_R + 0.004f)
                    val neutralRing = maxOf(5.5.dp.toPx(), lensR * 0.092f)

                    drawCircle(
                        color = Color(0xFFFAF6EE).copy(alpha = fillAlpha),
                        radius = lensR,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = targetColor.copy(alpha = fillAlpha),
                        radius = (lensR - neutralRing).coerceAtLeast(4f),
                        center = Offset(cx, cy)
                    )
                }
            }

            Image(
                painter = painterResource(id = R.drawable.loupe_atelier_brass),
                contentDescription = "Lupa de ateliê",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        }

        val hintText = if (isScanning) "Buscando cor..." else "Segure p/ espiar"
        val hintAlpha = if (isScanning) 0.92f else (1f - peekProgress * 2.5f).coerceIn(0f, 1f)
        if (hintAlpha > 0.02f) {
            Surface(
                color = Color(0xBF1E160D),
                shape = RoundedCornerShape(99.dp),
                border = BorderStroke(0.8.dp, Color(0x55E8C97E)),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .alpha(hintAlpha)
            ) {
                Text(
                    text = hintText,
                    color = Color(0xFFFAF6EE),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
internal fun AtelierTargetBrassPlaque(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .width(214.dp)
            .height(30.dp)
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color(0x45180F06),
                spotColor = Color(0x55180F06)
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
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
            letterSpacing = 0.9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
    }
}
