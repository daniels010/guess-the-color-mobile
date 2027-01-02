package com.danielsouza.guessthecolor.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielsouza.guessthecolor.R
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Moldura de museu em 9-slice real com repetição ping-pong:
 * - Modo Claro: Entalhada Ampla (Zoom) — frame_atelier_light.png
 * - Modo Escuro: Entalhada Integrada (Louvre) — frame_atelier_dark.png
 */
@Composable
fun AtelierFrameBox(
    isDarkTheme: Boolean,
    borderWidth: Dp,
    modifier: Modifier = Modifier,
    tileEdges: Boolean = true,
    shadowElevation: Dp = 14.dp,
    shadowOffsetX: Dp = 0.dp,
    shadowOffsetY: Dp = 7.dp,
    shadowAlpha: Float = 0.45f,
    contactShadowAlpha: Float = 0f,
    innerShadowStrength: Float = 0.42f,
    content: @Composable BoxScope.() -> Unit
) {
    val frameRes = if (isDarkTheme) R.drawable.frame_atelier_dark else R.drawable.frame_atelier_light
    val sliceRatio = if (isDarkTheme) 91f / 480f else 98f / 480f
    val frameBitmap = ImageBitmap.imageResource(id = frameRes)

    val frameColorFilter = remember(isDarkTheme) {
        if (isDarkTheme) {
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.93f, 0f, 0f, 0f, 0f,
                        0f, 0.93f, 0f, 0f, 0f,
                        0f, 0f, 0.93f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        } else {
            null
        }
    }

    val wallShadowColor = remember(isDarkTheme, shadowAlpha) {
        val base = if (isDarkTheme) Color.Black else Color(0xFF1A1006)
        base.copy(alpha = shadowAlpha.coerceIn(0f, 1f))
    }

    val contactShadowColor = remember(isDarkTheme, contactShadowAlpha) {
        val base = if (isDarkTheme) Color.Black else Color(0xFF1F1206)
        base.copy(alpha = contactShadowAlpha.coerceIn(0f, 1f))
    }

    Box(
        propagateMinConstraints = true,
        modifier = modifier
            .drawBehind {
                drawIntoCanvas { canvas ->
                    // 1. Sombra projetada (distância da parede)
                    val castPaint = Paint()
                    val castFp = castPaint.asFrameworkPaint()
                    castFp.color = android.graphics.Color.TRANSPARENT
                    castFp.setShadowLayer(
                        shadowElevation.toPx(),
                        shadowOffsetX.toPx(),
                        shadowOffsetY.toPx(),
                        wallShadowColor.toArgb()
                    )
                    canvas.drawRect(1f, 1f, size.width - 1f, size.height - 1f, castPaint)

                    // 2. Sombra de contato rente à parede (ativa apenas no quadro encostado na parede)
                    if (contactShadowAlpha > 0f) {
                        val contactPaint = Paint()
                        val contactFp = contactPaint.asFrameworkPaint()
                        contactFp.color = android.graphics.Color.TRANSPARENT
                        contactFp.setShadowLayer(
                            2.4.dp.toPx(),
                            0f,
                            1.5.dp.toPx(),
                            contactShadowColor.toArgb()
                        )
                        canvas.drawRect(1f, 1f, size.width - 1f, size.height - 1f, contactPaint)
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .padding(borderWidth)
                .drawWithContent {
                    drawContent()
                    val topDepth = 8.5.dp.toPx()
                    val sideDepth = 5.dp.toPx()

                    // Sombra interna vinda do holofote de teto (forte no topo, simétrica nas laterais)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = innerShadowStrength), Color.Transparent),
                            startY = 0f,
                            endY = topDepth
                        ),
                        size = Size(size.width, topDepth)
                    )
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Black.copy(alpha = innerShadowStrength * 0.45f), Color.Transparent),
                            startX = 0f,
                            endX = sideDepth
                        ),
                        size = Size(sideDepth, size.height)
                    )
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = innerShadowStrength * 0.45f)),
                            startX = size.width - sideDepth,
                            endX = size.width
                        ),
                        topLeft = Offset(size.width - sideDepth, 0f),
                        size = Size(sideDepth, size.height)
                    )
                    drawRect(
                        color = Color(0xFF180F06).copy(alpha = innerShadowStrength * 0.60f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                },
            contentAlignment = Alignment.Center,
            content = content
        )

        Canvas(modifier = Modifier.matchParentSize()) {
            drawNineSliceFrame(
                bitmap = frameBitmap,
                sliceRatio = sliceRatio,
                borderPx = borderWidth.toPx().roundToInt(),
                tileEdges = tileEdges,
                colorFilter = frameColorFilter
            )
        }
    }
}

private fun DrawScope.drawNineSliceFrame(
    bitmap: ImageBitmap,
    sliceRatio: Float,
    borderPx: Int,
    tileEdges: Boolean,
    colorFilter: ColorFilter?
) {
    val dstW = size.width.roundToInt()
    val dstH = size.height.roundToInt()
    if (dstW <= 0 || dstH <= 0) return

    val b = borderPx.coerceIn(1, minOf(dstW, dstH) / 2)
    val srcW = bitmap.width
    val srcH = bitmap.height
    val s = (srcW * sliceRatio).roundToInt().coerceIn(1, minOf(srcW, srcH) / 2 - 1)
    val srcMidW = srcW - 2 * s
    val srcMidH = srcH - 2 * s
    val dstMidW = max(0, dstW - 2 * b)
    val dstMidH = max(0, dstH - 2 * b)

    // 1. Quatro cantos originais sem distorção
    drawImage(bitmap, IntOffset(0, 0), IntSize(s, s), IntOffset(0, 0), IntSize(b, b), colorFilter = colorFilter)
    drawImage(bitmap, IntOffset(srcW - s, 0), IntSize(s, s), IntOffset(dstW - b, 0), IntSize(b, b), colorFilter = colorFilter)
    drawImage(bitmap, IntOffset(0, srcH - s), IntSize(s, s), IntOffset(0, dstH - b), IntSize(b, b), colorFilter = colorFilter)
    drawImage(bitmap, IntOffset(srcW - s, srcH - s), IntSize(s, s), IntOffset(dstW - b, dstH - b), IntSize(b, b), colorFilter = colorFilter)

    // 2. Barras superior e inferior com repetição ping-pong ímpar (emenda invisível)
    if (dstMidW > 0) {
        val naturalTileW = (srcMidW.toFloat() / s.toFloat()) * b
        var tilesX = if (tileEdges && naturalTileW > 1f) max(1, ceil(dstMidW / naturalTileW).toInt()) else 1
        if (tileEdges && tilesX > 1 && tilesX % 2 == 0) tilesX += 1
        for (i in 0 until tilesX) {
            val x0 = b + (dstMidW * i) / tilesX
            val x1 = b + (dstMidW * (i + 1)) / tilesX
            val segW = x1 - x0
            if (segW > 0) {
                val drawBars = {
                    drawImage(bitmap, IntOffset(s, 0), IntSize(srcMidW, s), IntOffset(x0, 0), IntSize(segW, b), colorFilter = colorFilter)
                    drawImage(bitmap, IntOffset(s, srcH - s), IntSize(srcMidW, s), IntOffset(x0, dstH - b), IntSize(segW, b), colorFilter = colorFilter)
                }
                if (i % 2 == 1) {
                    scale(scaleX = -1f, scaleY = 1f, pivot = Offset((x0 + x1) / 2f, 0f)) { drawBars() }
                } else {
                    drawBars()
                }
            }
        }
    }

    // 3. Barras esquerda e direita com repetição ping-pong ímpar
    if (dstMidH > 0) {
        val naturalTileH = (srcMidH.toFloat() / s.toFloat()) * b
        var tilesY = if (tileEdges && naturalTileH > 1f) max(1, ceil(dstMidH / naturalTileH).toInt()) else 1
        if (tileEdges && tilesY > 1 && tilesY % 2 == 0) tilesY += 1
        for (i in 0 until tilesY) {
            val y0 = b + (dstMidH * i) / tilesY
            val y1 = b + (dstMidH * (i + 1)) / tilesY
            val segH = y1 - y0
            if (segH > 0) {
                val drawSides = {
                    drawImage(bitmap, IntOffset(0, s), IntSize(s, srcMidH), IntOffset(0, y0), IntSize(b, segH), colorFilter = colorFilter)
                    drawImage(bitmap, IntOffset(srcW - s, s), IntSize(s, srcMidH), IntOffset(dstW - b, y0), IntSize(b, segH), colorFilter = colorFilter)
                }
                if (i % 2 == 1) {
                    scale(scaleX = 1f, scaleY = -1f, pivot = Offset(0f, (y0 + y1) / 2f)) { drawSides() }
                } else {
                    drawSides()
                }
            }
        }
    }
}

@Composable
fun AtelierFramedButton(
    onClick: () -> Unit,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    borderWidth: Dp = 8.5.dp,
    shadowElevation: Dp = 24.dp,
    shadowOffsetY: Dp = 15.dp,
    innerShadowStrength: Float = 0.40f,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.982f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "atelierButtonScale"
    )
    val pressDropDp by animateFloatAsState(
        targetValue = if (isPressed) 3f else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "atelierButtonOffset"
    )

    AtelierFrameBox(
        isDarkTheme = isDarkTheme,
        borderWidth = borderWidth,
        tileEdges = true,
        shadowElevation = if (isPressed) 7.dp else shadowElevation,
        shadowOffsetX = 0.dp,
        shadowOffsetY = if (isPressed) 4.dp else shadowOffsetY,
        shadowAlpha = if (isDarkTheme) 0.78f else 0.48f,
        contactShadowAlpha = 0f, // Botões flutuam em 1º plano (sem sombra de contato)
        innerShadowStrength = innerShadowStrength,
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = pressDropDp * density
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        content = content
    )
}

/**
 * Plaquinha realista de museu em latão escovado, parafusada rente à parede (sombra de contato 1.8dp).
 */
@Composable
fun AtelierMuseumPlaque(
    title: String,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val plaqueColorFilter = remember(isDarkTheme) {
        if (isDarkTheme) {
            ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.88f, 0f, 0f, 0f, 0f,
                        0f, 0.88f, 0f, 0f, 0f,
                        0f, 0f, 0.88f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        } else {
            null
        }
    }
    // Sombra de contato ultra-rente (placa metálica de ~2mm parafusada direto na parede)
    val wallShadowColor = remember(isDarkTheme) {
        if (isDarkTheme) Color(0xD9000000) else Color(0x88211306)
    }
    val engravedInk = if (isDarkTheme) Color(0xFF1A1105) else Color(0xFF231708)

    Box(
        modifier = modifier
            .aspectRatio(640f / 125f)
            .drawBehind {
                drawIntoCanvas { canvas ->
                    val paint = Paint()
                    val fp = paint.asFrameworkPaint()
                    fp.color = android.graphics.Color.TRANSPARENT
                    fp.setShadowLayer(
                        1.8.dp.toPx(),
                        0f,
                        1.1.dp.toPx(),
                        wallShadowColor.toArgb()
                    )
                    val r = size.height / 2f
                    canvas.drawRoundRect(
                        left = 2f,
                        top = 2f,
                        right = size.width - 2f,
                        bottom = size.height - 2f,
                        radiusX = r,
                        radiusY = r,
                        paint = paint
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.plaque_atelier_brass),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = plaqueColorFilter,
            modifier = Modifier.fillMaxSize()
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp,
                shadow = Shadow(
                    color = Color(0x66FFF2C8),
                    offset = Offset(0f, 1f),
                    blurRadius = 0.5f
                )
            ),
            color = engravedInk,
            maxLines = 1
        )
    }
}

@Composable
fun AtelierHangingWire(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val wireColor = if (isDarkTheme) Color(0x99CBB072) else Color(0xAA7A5C3F)
    val nailFill = if (isDarkTheme) Color(0xFFD8BC7B) else Color(0xFFC5A154)
    val nailStroke = if (isDarkTheme) Color(0xFF38280E) else Color(0xFF5E4419)

    Canvas(modifier = modifier.size(width = 82.dp, height = 22.dp)) {
        val centerX = size.width / 2f
        val nailY = 5.dp.toPx()
        val bottomY = size.height

        drawLine(
            color = wireColor,
            start = Offset(centerX, nailY),
            end = Offset(10.dp.toPx(), bottomY),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = wireColor,
            start = Offset(centerX, nailY),
            end = Offset(size.width - 10.dp.toPx(), bottomY),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.25f),
            radius = 3.2.dp.toPx(),
            center = Offset(centerX + 0.8.dp.toPx(), nailY + 1.4.dp.toPx())
        )
        drawCircle(
            color = nailFill,
            radius = 3.dp.toPx(),
            center = Offset(centerX, nailY)
        )
        drawCircle(
            color = nailStroke,
            radius = 3.dp.toPx(),
            center = Offset(centerX, nailY),
            style = Stroke(width = 0.9.dp.toPx())
        )
    }
}