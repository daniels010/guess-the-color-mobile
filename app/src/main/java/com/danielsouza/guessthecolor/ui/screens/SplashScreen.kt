package com.danielsouza.guessthecolor.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.danielsouza.guessthecolor.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SplashLinenFallback = Color(0xFFF1EDE3)

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val nozzleSplitRatio = 0.74f

    val tubeAlpha = remember { Animatable(0f) }
    val tubeScaleX = remember { Animatable(1f) }
    val tubeScaleY = remember { Animatable(1f) }
    val paintReveal = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Respiro inicial para o cold start (Room + MenuScreen) estabilizar antes de animar
        delay(220)

        // 1) Tubo vazio aparece suavemente
        tubeAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )

        delay(90)

        // 2) Tubo dá a "espremidinha" elástica nas laterais
        launch {
            tubeScaleX.animateTo(
                targetValue = 0.89f,
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            )
            tubeScaleX.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            tubeScaleY.animateTo(
                targetValue = 1.05f,
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            )
            tubeScaleY.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        // 3) Tinta sobe saindo direto do bico durante o aperto
        delay(90)
        paintReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
        )

        // 4) Breve respiro no logo completo e entra no Menu
        delay(420)
        onFinished()
    }

    val logoPainter = painterResource(id = R.drawable.logo_paint_tube)
    val linenBgPainter = painterResource(id = R.drawable.splash_linen_bg)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashLinenFallback),
        contentAlignment = Alignment.Center
    ) {
        // Fundo em tela cheia com textura real de linho
        Image(
            painter = linenBgPainter,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Palco do logo com bordas fundidas suavemente no linho (ZERO recomposição por frame)
        Box(
            modifier = Modifier
                .size(250.dp)
                .graphicsLayer {
                    alpha = tubeAlpha.value
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    // Dissolve suavemente as bordas externas do quadrado no linho de fundo
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to Color.Black,
                            0.72f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Camada 1: Tinta subindo de baixo para cima a partir do bico
            Image(
                painter = logoPainter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val progress = paintReveal.value
                        scaleY = 0.86f + (0.14f * progress)
                        transformOrigin = TransformOrigin(0.5f, nozzleSplitRatio)
                    }
                    .drawWithContent {
                        val progress = paintReveal.value
                        if (progress > 0.005f) {
                            val revealTop = size.height * (nozzleSplitRatio * (1f - progress))
                            val revealBottom = size.height * (nozzleSplitRatio + 0.02f)
                            clipRect(top = revealTop, bottom = revealBottom) {
                                this@drawWithContent.drawContent()
                            }
                        }
                    }
            )

            // Camada 2: Tubo metálico na base (dá a espremidinha elástica)
            Image(
                painter = logoPainter,
                contentDescription = "Guess The Color",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = tubeScaleX.value
                        scaleY = tubeScaleY.value
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .drawWithContent {
                        clipRect(top = size.height * nozzleSplitRatio, bottom = size.height) {
                            this@drawWithContent.drawContent()
                        }
                    }
            )
        }
    }
}