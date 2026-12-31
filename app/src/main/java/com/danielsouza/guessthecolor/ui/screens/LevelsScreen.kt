package com.danielsouza.guessthecolor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielsouza.guessthecolor.R
import com.danielsouza.guessthecolor.core.datalocal.LevelProgressEntity
import com.danielsouza.guessthecolor.ui.components.AtelierFrameBox
import com.danielsouza.guessthecolor.ui.theme.GameTheme

@Composable
fun LevelsScreen(
    totalLevels: Int,
    progressMap: Map<Int, LevelProgressEntity>,
    onLevelSelected: (Int) -> Unit,
    onBack: () -> Unit,
    isDarkTheme: Boolean = GameTheme.colors.background.luminance() < 0.5f
) {
    val colors = GameTheme.colors
    val completedCount = progressMap.values.count { it.completed }
    val maxUnlocked = ((progressMap.values
        .filter { it.completed }
        .maxOfOrNull { it.levelNumber } ?: 0) + 1).coerceAtMost(totalLevels)

    val levels = remember(totalLevels) { (1..totalLevels).toList() }

    val plaqueNumColor = if (isDarkTheme) Color(0xFFEDD59B) else Color(0xFF6E5118)
    val plaquePctColor = if (isDarkTheme) Color(0xFFD4B161) else Color(0xFFAE822B)
    val surfacePillBg = if (isDarkTheme) Color(0xE6191817) else Color(0xEEFAF6EE)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                // Foco de luz de teto + vinheta sutil (mesma iluminação do Menu)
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Cabeçalho com Plaquinha de Latão
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onBack,
                    color = surfacePillBg,
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(38.dp)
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
                    title = "Galeria de Fases",
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.size(width = 160.dp, height = 32.dp)
                )

                Surface(
                    color = surfacePillBg,
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$completedCount",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = plaquePctColor
                        )
                        Text(
                            text = "/$totalLevels",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Grade 3 colunas com moldura 5.5dp + Moldura Suave nas bloqueadas
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(levels, key = { it }) { level ->
                    val progress = progressMap[level]
                    val isCompleted = progress?.completed == true
                    val isCurrent = !isCompleted && level == maxUnlocked
                    val isUnlocked = level <= maxUnlocked

                    LevelExhibitCard(
                        level = level,
                        swatchColor = galleryLevelColor(level),
                        isCompleted = isCompleted,
                        isCurrent = isCurrent,
                        isUnlocked = isUnlocked,
                        bestAccuracy = progress?.bestAccuracyPercent?.toFloat() ?: 0f,
                        isDarkTheme = isDarkTheme,
                        plaqueNumColor = plaqueNumColor,
                        plaquePctColor = plaquePctColor,
                        surfacePillBg = surfacePillBg,
                        onClick = { if (isUnlocked) onLevelSelected(level) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelExhibitCard(
    level: Int,
    swatchColor: Color,
    isCompleted: Boolean,
    isCurrent: Boolean,
    isUnlocked: Boolean,
    bestAccuracy: Float,
    isDarkTheme: Boolean,
    plaqueNumColor: Color,
    plaquePctColor: Color,
    surfacePillBg: Color,
    onClick: () -> Unit
) {
    val colors = GameTheme.colors
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = isUnlocked,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        if (isUnlocked) {
            AtelierFrameBox(
                isDarkTheme = isDarkTheme,
                borderWidth = 5.5.dp,
                shadowElevation = if (isCurrent) 14.dp else 8.dp,
                shadowOffsetX = 0.dp,
                shadowOffsetY = if (isCurrent) 7.dp else 4.dp,
                shadowAlpha = if (isDarkTheme) 0.72f else if (isCurrent) 0.40f else 0.30f,
                innerShadowStrength = 0.38f,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .offset(y = if (isCurrent) (-2).dp else 0.dp)
            ) {
                // Passe-partout neutro claro (#FAF6EE) protegendo a fidelidade da cor
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFAF6EE))
                        .padding(5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(3.dp))
                                .background(swatchColor)
                                .border(
                                    width = 0.8.dp,
                                    color = Color.Black.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(3.dp)
                                )
                        ) {
                            if (bestAccuracy >= 90f) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(Color(0xFFF3DC9B), Color(0xFFB68C3A))
                                            )
                                        )
                                        .border(0.8.dp, Color(0xA648310C), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = "Maestria",
                                        tint = Color(0xFF241706),
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        // Fase atual desbloqueada ("JOGAR")
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFFFAF6EE), Color(0xFFEDE4D3))
                                    )
                                )
                                .drawBehind {
                                    drawRoundRect(
                                        color = Color(0xA6B68C3A),
                                        cornerRadius = CornerRadius(3.dp.toPx()),
                                        style = Stroke(
                                            width = 1.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                                        )
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Brush,
                                    contentDescription = null,
                                    tint = Color(0xFFB88E3D),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "JOGAR",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = Color(0xFF6B501A)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Fase bloqueada — Estilo "Moldura Suave"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .alpha(0.38f)
            ) {
                AtelierFrameBox(
                    isDarkTheme = isDarkTheme,
                    borderWidth = 5.5.dp,
                    shadowElevation = 4.dp,
                    shadowOffsetX = 0.dp,
                    shadowOffsetY = 2.dp,
                    shadowAlpha = if (isDarkTheme) 0.45f else 0.18f,
                    innerShadowStrength = 0.20f,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(surfacePillBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Bloqueada",
                                tint = colors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = level.toString().padStart(2, '0'),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Etiqueta abaixo de cada quadrinho
        when {
            isCompleted -> {
                Surface(
                    color = surfacePillBg,
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#$level",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = plaqueNumColor
                        )
                        Text(
                            text = "${"%.0f".format(bestAccuracy)}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = plaquePctColor
                        )
                    }
                }
            }

            isCurrent -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFECD59C), Color(0xFFC8A04D))
                            )
                        )
                        .border(1.dp, Color(0xFF8C6A27), RoundedCornerShape(99.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Fase $level",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF211506)
                    )
                }
            }

            else -> {
                Text(
                    text = "Fase $level",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textMuted.copy(alpha = 0.75f),
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
internal fun GalleryBrassHeaderPlaque(
    title: String,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val brassFilter = remember(isDarkTheme) {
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
        } else null
    }
    val shadowColor = if (isDarkTheme) Color.Black.copy(alpha = 0.75f) else Color(0x781A1006)

    Box(
        modifier = modifier.drawBehind {
            drawIntoCanvas { canvas ->
                val paint = Paint()
                val fp = paint.asFrameworkPaint()
                fp.color = android.graphics.Color.TRANSPARENT
                fp.setShadowLayer(
                    1.8.dp.toPx(),
                    0f,
                    1.1.dp.toPx(),
                    shadowColor.toArgb()
                )
                canvas.drawRoundRect(
                    left = 2f,
                    top = 2f,
                    right = size.width - 2f,
                    bottom = size.height - 2f,
                    radiusX = size.height / 2f,
                    radiusY = size.height / 2f,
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
            colorFilter = brassFilter,
            modifier = Modifier.fillMaxSize()
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF231708),
                shadow = Shadow(
                    color = Color(0x73FFF2C8),
                    offset = Offset(0f, 1f),
                    blurRadius = 0.5f
                )
            )
        )
    }
}

internal fun galleryLevelColor(levelNumber: Int): Color {
    val palette = listOf(
        Color(0xFFE86A2C),
        Color(0xFF2E8B57),
        Color(0xFF7B3FA0),
        Color(0xFF3A94B8),
        Color(0xFFD98A9C),
        Color(0xFF708238),
        Color(0xFFC85A32),
        Color(0xFF465B8C),
        Color(0xFFD4A83A),
        Color(0xFF2F6F6D),
        Color(0xFF8C3B4A),
        Color(0xFF6E7F8D),
        Color(0xFFA36B43),
        Color(0xFF5D4B7A),
        Color(0xFFC44536)
    )
    return palette[((levelNumber - 1).coerceAtLeast(0)) % palette.size]
}