package com.danielsouza.guessthecolor.gameplay

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.danielsouza.guessthecolor.R
import com.danielsouza.guessthecolor.ui.components.AtelierFrameBox
import com.danielsouza.guessthecolor.ui.screens.GalleryBrassHeaderPlaque
import com.danielsouza.guessthecolor.ui.theme.GameTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val GameplayBgGlowDark = listOf(Color(0x1DFFE8B4), Color.Transparent)
private val GameplayBgGlowLight = listOf(Color(0x3DFFF7E0), Color.Transparent)
private val GameplayBgVignetteDark = listOf(Color.Transparent, Color(0x4D000000))
private val GameplayBgVignetteLight = listOf(Color.Transparent, Color(0x1F000000))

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
                        colors = if (isDarkTheme) GameplayBgGlowDark else GameplayBgGlowLight,
                        center = Offset(size.width * 0.28f, size.height * 0.14f),
                        radius = size.width * 1.05f
                    )
                )
                drawRect(
                    brush = Brush.linearGradient(
                        colors = if (isDarkTheme) GameplayBgVignetteDark else GameplayBgVignetteLight,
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
