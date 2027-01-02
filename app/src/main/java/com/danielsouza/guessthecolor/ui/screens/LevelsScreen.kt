package com.danielsouza.guessthecolor.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielsouza.guessthecolor.R
import com.danielsouza.guessthecolor.core.catalog.ArtPeriodId
import com.danielsouza.guessthecolor.core.catalog.ArtworkInfo
import com.danielsouza.guessthecolor.core.datalocal.LevelProgressEntity
import com.danielsouza.guessthecolor.ui.components.AtelierFrameBox
import com.danielsouza.guessthecolor.ui.theme.GameTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PAGE_SIZE = 12

/**
 * Cache LRU de miniaturas (160px, RGB_565) decodificadas fora da UI thread
 * para troca instantânea entre as páginas de 12 obras.
 */
private object ArtworkThumbnailCache {
    private val cache = LruCache<Int, ImageBitmap>(64)

    fun get(@DrawableRes resId: Int): ImageBitmap? = cache.get(resId)

    suspend fun load(context: Context, @DrawableRes resId: Int): ImageBitmap? {
        cache.get(resId)?.let { return it }
        return withContext(Dispatchers.IO) {
            cache.get(resId)?.let { return@withContext it }
            try {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = 4
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val bmp = BitmapFactory.decodeResource(context.resources, resId, opts)
                    ?: return@withContext null
                val img = bmp.asImageBitmap()
                cache.put(resId, img)
                img
            } catch (_: Exception) {
                null
            }
        }
    }
}

@Composable
private fun rememberArtworkThumbnail(@DrawableRes resId: Int): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val cached = remember(resId) { ArtworkThumbnailCache.get(resId) }
    val bitmap by produceState(initialValue = cached, key1 = resId) {
        if (value == null) {
            value = ArtworkThumbnailCache.load(context, resId)
        }
    }
    return bitmap
}

@Composable
fun LevelsScreen(
    period: ArtPeriodId,
    artworks: List<ArtworkInfo>,
    progressMap: Map<Int, LevelProgressEntity>,
    onArtworkSelected: (ArtworkInfo) -> Unit,
    onBack: () -> Unit,
    isDarkTheme: Boolean = GameTheme.colors.background.luminance() < 0.5f
) {
    val colors = GameTheme.colors
    val totalLevels = artworks.size
    val completedCount = remember(artworks, progressMap) {
        artworks.count { progressMap[it.storageLevelNumber]?.completed == true }
    }
    val maxUnlockedPhase = remember(artworks, progressMap, totalLevels) {
        ((artworks
            .filter { progressMap[it.storageLevelNumber]?.completed == true }
            .maxOfOrNull { it.phaseNumber } ?: 0) + 1).coerceAtMost(totalLevels.coerceAtLeast(1))
    }

    val totalPages = ((totalLevels + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
    val initialPage = ((maxUnlockedPhase - 1) / PAGE_SIZE).coerceIn(0, totalPages - 1)
    var currentPage by remember(period.id) { mutableIntStateOf(initialPage) }

    val pageArtworks = remember(artworks, currentPage) {
        val from = currentPage * PAGE_SIZE
        val to = (from + PAGE_SIZE).coerceAtMost(artworks.size)
        if (from < to) artworks.subList(from, to) else emptyList()
    }

    val plaqueNumColor = if (isDarkTheme) Color(0xFFEDD59B) else Color(0xFF6E5118)
    val plaquePctColor = if (isDarkTheme) Color(0xFFD4B161) else Color(0xFFAE822B)
    val surfacePillBg = if (isDarkTheme) Color(0xE6191817) else Color(0xEEFAF6EE)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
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
            // Cabeçalho com Plaquinha de Latão do Período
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
                    title = period.displayName,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.size(width = 164.dp, height = 32.dp)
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

            Spacer(Modifier.height(12.dp))

            // Grade 3x4 (apenas 12 obras por página, preservando a moldura barroca original sem lag)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(
                    items = pageArtworks,
                    key = { it.id }
                ) { artwork ->
                    val progress = progressMap[artwork.storageLevelNumber]
                    val isCompleted = progress?.completed == true
                    val isCurrent = !isCompleted && artwork.phaseNumber == maxUnlockedPhase
                    val isUnlocked = artwork.phaseNumber <= maxUnlockedPhase

                    ArtworkExhibitCard(
                        artwork = artwork,
                        isCompleted = isCompleted,
                        isCurrent = isCurrent,
                        isUnlocked = isUnlocked,
                        bestAccuracy = progress?.bestAccuracyPercent?.toFloat() ?: 0f,
                        isDarkTheme = isDarkTheme,
                        plaqueNumColor = plaqueNumColor,
                        plaquePctColor = plaquePctColor,
                        surfacePillBg = surfacePillBg,
                        onClick = { if (isUnlocked) onArtworkSelected(artwork) }
                    )
                }
            }

            // Barra de paginação de Salas (12 em 12 obras)
            if (totalPages > 1) {
                Spacer(Modifier.height(6.dp))
                GalleryPaginationBar(
                    currentPage = currentPage,
                    totalPages = totalPages,
                    isDarkTheme = isDarkTheme,
                    surfacePillBg = surfacePillBg,
                    plaqueNumColor = plaqueNumColor,
                    onPageChange = { currentPage = it.coerceIn(0, totalPages - 1) }
                )
            }
        }
    }
}

@Composable
private fun GalleryPaginationBar(
    currentPage: Int,
    totalPages: Int,
    isDarkTheme: Boolean,
    surfacePillBg: Color,
    plaqueNumColor: Color,
    onPageChange: (Int) -> Unit
) {
    val colors = GameTheme.colors
    val hasPrev = currentPage > 0
    val hasNext = currentPage < totalPages - 1

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = { if (hasPrev) onPageChange(currentPage - 1) },
            enabled = hasPrev,
            color = surfacePillBg,
            shape = RoundedCornerShape(11.dp),
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (hasPrev) 2.dp else 0.dp,
            modifier = Modifier
                .size(38.dp)
                .alpha(if (hasPrev) 1f else 0.35f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Página anterior",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Botões numéricos de página (1..5)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (page in 0 until totalPages) {
                val selected = page == currentPage
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFFECD59C), Color(0xFFC8A04D))
                                )
                            )
                            .border(1.dp, Color(0xFF8C6A27), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${page + 1}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF211506)
                        )
                    }
                } else {
                    Surface(
                        onClick = { onPageChange(page) },
                        color = surfacePillBg,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${page + 1}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDarkTheme) plaqueNumColor.copy(alpha = 0.8f) else colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        Surface(
            onClick = { if (hasNext) onPageChange(currentPage + 1) },
            enabled = hasNext,
            color = surfacePillBg,
            shape = RoundedCornerShape(11.dp),
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = if (hasNext) 2.dp else 0.dp,
            modifier = Modifier
                .size(38.dp)
                .alpha(if (hasNext) 1f else 0.35f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Próxima página",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun ArtworkExhibitCard(
    artwork: ArtworkInfo,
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
            val thumb = rememberArtworkThumbnail(artwork.drawableRes)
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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFAF6EE))
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFEDE4D3))
                            .border(
                                width = 0.8.dp,
                                color = Color.Black.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(3.dp)
                            )
                    ) {
                        if (thumb != null) {
                            Image(
                                bitmap = thumb,
                                contentDescription = artwork.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(if (isCompleted) 1f else 0.90f)
                            )
                        }

                        if (isCompleted && bestAccuracy >= 90f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(18.dp)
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
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        } else if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color(0xCC1C140A))
                                    .padding(vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Brush,
                                        contentDescription = null,
                                        tint = Color(0xFFF0D9A0),
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = "JOGAR",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        color = Color(0xFFFAF6EE)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Fase bloqueada — Moldura Barroca Suave original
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
                                text = artwork.phaseNumber.toString().padStart(2, '0'),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        when {
            isCompleted -> {
                Surface(
                    color = surfacePillBg,
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${artwork.phaseNumber}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = plaqueNumColor
                        )
                        Text(
                            text = "${"%.0f".format(bestAccuracy)}%",
                            fontSize = 10.5.sp,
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
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Fase ${artwork.phaseNumber}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF211506)
                    )
                }
            }

            else -> {
                Text(
                    text = "Fase ${artwork.phaseNumber}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textMuted.copy(alpha = 0.75f)
                )
            }
        }

        Spacer(Modifier.height(1.dp))

        Text(
            text = artwork.title,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = if (isUnlocked) colors.textPrimary else colors.textMuted.copy(alpha = 0.70f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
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
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
    }
}

internal fun galleryLevelColor(levelNumber: Int): Color {
    val palette = listOf(
        Color(0xFFE86A2C), Color(0xFF2E8B57), Color(0xFF7B3FA0),
        Color(0xFF3A94B8), Color(0xFFD98A9C), Color(0xFF708238),
        Color(0xFFC85A32), Color(0xFF465B8C), Color(0xFFD4A83A),
        Color(0xFF2F6F6D), Color(0xFF8C3B4A), Color(0xFF6E7F8D),
        Color(0xFFA36B43), Color(0xFF5D4B7A), Color(0xFFC44536)
    )
    return palette[((levelNumber - 1).coerceAtLeast(0)) % palette.size]
}
