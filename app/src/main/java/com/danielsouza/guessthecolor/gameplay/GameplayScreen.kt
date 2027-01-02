package com.danielsouza.guessthecolor.gameplay

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.danielsouza.guessthecolor.R
import com.danielsouza.guessthecolor.core.catalog.ArtworkInfo
import com.danielsouza.guessthecolor.core.domain.model.ColorRgb
import com.danielsouza.guessthecolor.core.domain.model.ColorSwatch
import com.danielsouza.guessthecolor.ui.components.AtelierFrameBox
import com.danielsouza.guessthecolor.ui.screens.GalleryBrassHeaderPlaque
import com.danielsouza.guessthecolor.ui.theme.GameTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Geometria calibrada do drawable loupe_atelier_brass.png (640x661)
private const val LOUPE_ASPECT = 640f / 661f
private const val LOUPE_LENS_CX = 0.3837f
private const val LOUPE_LENS_CY = 0.3716f
private const val LOUPE_LENS_R = 0.3267f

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
    val artwork = state.artwork
    val sampledPoint = state.sampledPoint
    val palette = round.modeConfig.palette

    val hasStory = artwork?.story?.isNotBlank() == true
    val shouldAutoShowStory = state.mode == GamePlayMode.STORY && hasStory
    var showStoryDialog by remember(artwork?.id, state.mode) { mutableStateOf(false) }
    var hasDismissedInitialStory by remember(artwork?.id, state.mode) { mutableStateOf(!shouldAutoShowStory) }
    var storyModalIsFirstOpen by remember(artwork?.id, state.mode) { mutableStateOf(shouldAutoShowStory) }

    LaunchedEffect(artwork?.id, state.mode, shouldAutoShowStory) {
        if (shouldAutoShowStory && !hasDismissedInitialStory) {
            delay(70L)
            showStoryDialog = true
        }
    }

    LaunchedEffect(showStoryDialog, hasDismissedInitialStory, state.phase) {
        val storyBlocking = showStoryDialog || !hasDismissedInitialStory
        controller.setTimerPaused(storyBlocking && state.phase is GameplayPhase.Selecting)
    }

    val plaqueNumColor = if (isDarkTheme) Color(0xFFEDD59B) else Color(0xFF6E5118)
    val plaquePctColor = if (isDarkTheme) Color(0xFFD4B161) else Color(0xFFAE822B)
    val surfacePillBg = if (isDarkTheme) Color(0xE6191817) else Color(0xEEFAF6EE)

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
                    -2.4f at 120; 2.4f at 240; -2.0f at 380; 2.0f at 520
                    -1.2f at 680; 1.2f at 820; 0f at 1100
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

    val headerTitle = if (state.mode == GamePlayMode.MULTIPLAYER) {
        "Multiplayer"
    } else {
        "Fase ${artwork?.phaseNumber ?: round.levelNumber}"
    }

    val artworkDrawableRes = artwork?.drawableRes ?: R.drawable.art_starry_night
    val artworkPainter = painterResource(id = artworkDrawableRes)
    val intrinsicAspect = remember(artworkDrawableRes, artworkPainter.intrinsicSize) {
        val sz = artworkPainter.intrinsicSize
        if (sz.width > 0f && sz.height > 0f) {
            (sz.width / sz.height).coerceIn(0.65f, 1.80f)
        } else {
            1.35f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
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
            // 1. TOP HUD
            AtelierTopHud(
                headerTitle = headerTitle,
                remainingSeconds = state.remainingSeconds,
                timeLimitSeconds = round.modeConfig.timeLimitSeconds,
                potentialMaxScore = state.potentialMaxScore,
                isDarkTheme = isDarkTheme,
                plaqueNumColor = plaqueNumColor,
                plaquePctColor = plaquePctColor,
                surfacePillBg = surfacePillBg,
                onBackToMenu = onBackToMenu
            )

            Spacer(Modifier.height(8.dp))

            // 2. PALCO CENTRAL EMPILHADO: Quadro Hero (aspect ratio original, limitado à área disponível) + Tubo Horizontal
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Área elástica do Quadro + Plaquinha + Autor:
                // A plaquinha acompanha a moldura com distância fixa (12.dp) em qualquer proporção de obra
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val captionReserve = if (artwork != null) 64.dp else 44.dp
                    val availW = maxWidth
                    val availH = (maxHeight - captionReserve).coerceAtLeast(80.dp)
                    val frameW = if ((availW / availH) > intrinsicAspect) {
                        availH * intrinsicAspect
                    } else {
                        availW
                    }
                    val frameH = if ((availW / availH) > intrinsicAspect) {
                        availH
                    } else {
                        availW / intrinsicAspect
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Moldura barroca igual à do Menu (14.dp, varia automaticamente com Claro/Escuro)
                        AtelierFrameBox(
                            isDarkTheme = isDarkTheme,
                            borderWidth = 14.dp,
                            tileEdges = false,
                            shadowElevation = 14.dp,
                            shadowOffsetX = 0.dp,
                            shadowOffsetY = 8.dp,
                            shadowAlpha = if (isDarkTheme) 0.74f else 0.38f,
                            contactShadowAlpha = if (isDarkTheme) 0.85f else 0.48f,
                            innerShadowStrength = 0.44f,
                            modifier = Modifier.size(width = frameW, height = frameH)
                        ) {
                            ArtworkLoupeStage(
                                drawableRes = artworkDrawableRes,
                                artworkTitle = artwork?.title ?: round.title,
                                targetColor = round.targetColor.toComposeColor(),
                                normX = sampledPoint?.normX ?: 0.5f,
                                normY = sampledPoint?.normY ?: 0.5f,
                                holdInitialScan = !hasDismissedInitialStory,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        AtelierTargetBrassPlaque(
                            text = artwork?.title ?: round.title.ifBlank { "Cor Alvo" },
                            onClick = if (hasStory) {
                                {
                                    storyModalIsFirstOpen = false
                                    showStoryDialog = true
                                }
                            } else null
                        )

                        if (artwork != null) {
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = artwork.subtitleLine,
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    lineHeightStyle = LineHeightStyle(
                                        alignment = LineHeightStyle.Alignment.Center,
                                        trim = LineHeightStyle.Trim.Both
                                    )
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // 3. TUBO DE TINTA HORIZONTAL (tampinha à esquerda, enchendo esquerda -> direita) + Badge abaixo
                AtelierHorizontalPaintTube(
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

                if (state.phase is GameplayPhase.Mixing) {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = surfacePillBg,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Text(
                            text = "Misturando pigmentos...",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = plaquePctColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
            }

            // 4. FAIXA DE AÇÕES (Limpar + Botão Dourado Misturar)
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

            // 5. GODÊ DE MADEIRA IMPRESSIONISTA (Toque +5% ou arraste ↑ / ↓)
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

        // POPUP "HISTÓRIA DA OBRA" — Fundo escurecido + Moldura com animação real de abrir/fechar
        val isStoryVisible = showStoryDialog && artwork != null && hasStory
        val dismissStory = {
            showStoryDialog = false
            hasDismissedInitialStory = true
        }

        AnimatedVisibility(
            visible = isStoryVisible,
            enter = fadeIn(tween(280)),
            exit = fadeOut(tween(230)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(29f)
        ) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDarkTheme) 0.72f else 0.56f))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClick = dismissStory
                    )
            )
        }

        AnimatedVisibility(
            visible = isStoryVisible,
            enter = fadeIn(tween(260)) +
                scaleIn(
                    initialScale = 0.72f,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) +
                slideInVertically(
                    initialOffsetY = { it / 5 },
                    animationSpec = spring(
                        dampingRatio = 0.76f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
            exit = fadeOut(tween(200)) +
                scaleOut(
                    targetScale = 0.74f,
                    animationSpec = tween(230, easing = FastOutSlowInEasing)
                ) +
                slideOutVertically(
                    targetOffsetY = { it / 5 },
                    animationSpec = tween(230, easing = FastOutSlowInEasing)
                ),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 22.dp, vertical = 28.dp)
                .zIndex(30f)
        ) {
            if (artwork != null) {
                AtelierArtworkStoryCard(
                    artwork = artwork,
                    isDarkTheme = isDarkTheme,
                    isFirstOpen = storyModalIsFirstOpen,
                    onDismiss = dismissStory
                )
            }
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
                    mode = state.mode,
                    artwork = artwork,
                    targetColor = round.targetColor,
                    palette = palette,
                    usedEntries = state.entries,
                    phase = finishedPhase,
                    isDarkTheme = isDarkTheme,
                    hasNextRound = state.hasNextRound,
                    onRetry = { controller.retryCurrentRound() },
                    onNext = { controller.loadNextRound() },
                    onBackToMenu = onBackToMenu
                )
            }
        }
    }
}

@Composable
private fun ArtworkLoupeStage(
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
private fun AtelierTargetBrassPlaque(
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

@Composable
private fun AtelierTopHud(
    headerTitle: String,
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
                title = headerTitle,
                isDarkTheme = isDarkTheme,
                modifier = Modifier
                    .size(width = 148.dp, height = 31.dp)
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

        Spacer(Modifier.height(8.dp))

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
private fun AtelierHorizontalPaintTube(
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

@Composable
private fun AtelierResultModal(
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
private fun AtelierArtworkStoryCard(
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
