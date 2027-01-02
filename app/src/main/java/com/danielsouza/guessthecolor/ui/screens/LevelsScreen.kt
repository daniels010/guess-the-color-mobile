@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.danielsouza.guessthecolor.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sign

internal const val LEVELS_PAGE_SIZE = 6 // Grade fixa 2x3 (6 obras por página, zero rolagem)

private data class CachedArtworkThumb(
    val bitmap: ImageBitmap,
    val aspectRatio: Float
)

private val GalleryVarnishSheenBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0x28FFFAE8),
        Color(0x0AFFFAE8),
        Color.Transparent,
        Color(0x1E000000)
    )
)

private val ScorePillBaseTextStyle = TextStyle(
    fontSize = 10.5.sp,
    lineHeight = 11.sp,
    fontWeight = FontWeight.Bold,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

private val MiniPlaqueTextStyle = TextStyle(
    fontSize = 8.2.sp,
    lineHeight = 9.sp,
    fontWeight = FontWeight.ExtraBold,
    letterSpacing = 0.35.sp,
    color = Color(0xFF3E2807),
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

private val DarkMiniBrassFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.90f, 0f, 0f, 0f, 0f,
            0f, 0.90f, 0f, 0f, 0f,
            0f, 0f, 0.90f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

/**
 * Cache LRU de miniaturas (160px, RGB_565) e proporções intrínsecas decodificadas
 * 100% fora da UI thread (com pré-aquecimento das páginas vizinhas para swipe fluido).
 */
private object ArtworkThumbnailCache {
    private val thumbCache = LruCache<Int, CachedArtworkThumb>(64)
    private val aspectCache = LruCache<Int, Float>(128)

    fun getThumb(@DrawableRes resId: Int): CachedArtworkThumb? = thumbCache.get(resId)

    fun getCachedAspectRatio(@DrawableRes resId: Int): Float? = aspectCache.get(resId)

    suspend fun prewarmAspectRatios(context: Context, resIds: List<Int>): Boolean {
        return withContext(Dispatchers.IO) {
            var updated = false
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            for (resId in resIds) {
                if (aspectCache.get(resId) != null) continue
                try {
                    BitmapFactory.decodeResource(context.resources, resId, opts)
                    val ar = if (opts.outWidth > 0 && opts.outHeight > 0) {
                        opts.outWidth.toFloat() / opts.outHeight.toFloat()
                    } else {
                        1.25f
                    }
                    aspectCache.put(resId, ar)
                    updated = true
                } catch (_: Exception) {
                    aspectCache.put(resId, 1.25f)
                }
            }
            updated
        }
    }

    suspend fun loadThumb(context: Context, @DrawableRes resId: Int): CachedArtworkThumb? {
        thumbCache.get(resId)?.let { return it }
        return withContext(Dispatchers.IO) {
            thumbCache.get(resId)?.let { return@withContext it }
            try {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = 4
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val bmp = BitmapFactory.decodeResource(context.resources, resId, opts)
                    ?: return@withContext null
                val ar = aspectCache.get(resId) ?: if (bmp.width > 0 && bmp.height > 0) {
                    bmp.width.toFloat() / bmp.height.toFloat()
                } else {
                    1.25f
                }
                val cached = CachedArtworkThumb(bmp.asImageBitmap(), ar)
                thumbCache.put(resId, cached)
                aspectCache.put(resId, ar)
                cached
            } catch (_: Exception) {
                null
            }
        }
    }
}

@Composable
private fun rememberArtworkThumb(@DrawableRes resId: Int): CachedArtworkThumb? {
    val context = LocalContext.current.applicationContext
    val cached = remember(resId) { ArtworkThumbnailCache.getThumb(resId) }
    val thumb by produceState(initialValue = cached, key1 = resId) {
        if (value == null) {
            value = ArtworkThumbnailCache.loadThumb(context, resId)
        }
    }
    return thumb
}

@Composable
fun LevelsScreen(
    period: ArtPeriodId,
    artworks: List<ArtworkInfo>,
    progressMap: Map<Int, LevelProgressEntity>,
    onArtworkSelected: (ArtworkInfo) -> Unit,
    onBack: () -> Unit,
    savedPage: Int? = null,
    isDarkTheme: Boolean = GameTheme.colors.background.luminance() < 0.5f
) {
    val colors = GameTheme.colors
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val totalLevels = artworks.size
    val completedCount = remember(artworks, progressMap) {
        artworks.count { progressMap[it.storageLevelNumber]?.completed == true }
    }
    val maxUnlockedPhase = remember(artworks, progressMap, totalLevels) {
        ((artworks
            .filter { progressMap[it.storageLevelNumber]?.completed == true }
            .maxOfOrNull { it.phaseNumber } ?: 0) + 1).coerceAtMost(totalLevels.coerceAtLeast(1))
    }

    val totalPages = ((totalLevels + LEVELS_PAGE_SIZE - 1) / LEVELS_PAGE_SIZE).coerceAtLeast(1)
    val defaultPage = ((maxUnlockedPhase - 1) / LEVELS_PAGE_SIZE).coerceIn(0, totalPages - 1)
    val initialPage = (savedPage ?: defaultPage).coerceIn(0, totalPages - 1)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { totalPages })

    // Pré-carrega proporções das 60 obras 1x em background (zero I/O na thread de UI)
    var aspectVersion by remember { mutableIntStateOf(0) }
    LaunchedEffect(artworks) {
        val changed = ArtworkThumbnailCache.prewarmAspectRatios(
            context = context,
            resIds = artworks.map { it.drawableRes }
        )
        if (changed) aspectVersion++
    }

    // Pré-decodifica miniaturas da página atual e das páginas vizinhas (-1 e +1) em background
    LaunchedEffect(pagerState.currentPage, artworks, maxUnlockedPhase) {
        val pagesToWarm = listOf(
            pagerState.currentPage,
            pagerState.currentPage + 1,
            pagerState.currentPage - 1
        ).filter { it in 0 until totalPages }

        withContext(Dispatchers.IO) {
            for (p in pagesToWarm) {
                val from = p * LEVELS_PAGE_SIZE
                val to = (from + LEVELS_PAGE_SIZE).coerceAtMost(artworks.size)
                for (i in from until to) {
                    val art = artworks[i]
                    if (art.phaseNumber <= maxUnlockedPhase) {
                        ArtworkThumbnailCache.loadThumb(context, art.drawableRes)
                    }
                }
            }
        }
    }

    val plaqueNumColor = if (isDarkTheme) Color(0xFFEDD59B) else Color(0xFF6E5118)
    val plaquePctColor = if (isDarkTheme) Color(0xFFD4B161) else Color(0xFFAE822B)
    val surfacePillBg = if (isDarkTheme) Color(0xE6191817) else Color(0xEEFAF6EE)
    val railColor = if (isDarkTheme) Color(0x2ED4B161) else Color(0x3D82663E)

    // Efeito elástico suave (rubber-band) quando o usuário tenta puxar a parede na vertical
    val rubberBandY = remember { Animatable(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                // Holofote geral forte no topo da parede de museu
                drawRect(
                    brush = Brush.radialGradient(
                        colors = if (isDarkTheme) {
                            listOf(
                                Color(0x58FFEAB0),
                                Color(0x28FFDE94),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                Color(0xCCFFFCEC),
                                Color(0x6EFFF7DA),
                                Color.Transparent
                            )
                        },
                        center = Offset(size.width * 0.5f, -size.height * 0.04f),
                        radius = size.width * 1.18f
                    )
                )
                // Gradiente vertical de profundidade da parede (claro no topo -> sombreado na base)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = if (isDarkTheme) {
                            listOf(
                                Color(0x22FFEAB2),
                                Color(0x08FFE29B),
                                Color(0x78000000)
                            )
                        } else {
                            listOf(
                                Color(0x66FFFBEE),
                                Color(0x18FFF8E2),
                                Color(0x343E2A10)
                            )
                        }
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
            // 1. Cabeçalho com Plaquinha de Latão do Período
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

            Spacer(Modifier.height(8.dp))

            // Trilho sutil de galeria abaixo do cabeçalho
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, railColor, railColor, Color.Transparent)
                        )
                    )
            )

            Spacer(Modifier.height(4.dp))

            // 2. Parede fixa de 6 obras (2x3) com swipe horizontal fluido entre páginas
            //    e animação elástica (rubber-band) se tentar puxar para cima/baixo (sem rolagem)
            HorizontalPager(
                state = pagerState,
                key = { page -> page },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var rawDrag = 0f
                        detectVerticalDragGestures(
                            onDragStart = { rawDrag = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                rawDrag += dragAmount
                                val damped = sign(rawDrag) * abs(rawDrag).toDouble().pow(0.72).toFloat().coerceAtMost(48f)
                                scope.launch { rubberBandY.snapTo(damped) }
                            },
                            onDragEnd = {
                                scope.launch {
                                    rubberBandY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = 0.52f,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    rubberBandY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = 0.52f,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            }
                        )
                    }
                    .graphicsLayer {
                        translationY = rubberBandY.value
                    }
            ) { pageIndex ->
                val pageArtworks = remember(artworks, pageIndex) {
                    val from = pageIndex * LEVELS_PAGE_SIZE
                    val to = (from + LEVELS_PAGE_SIZE).coerceAtMost(artworks.size)
                    if (from < to) artworks.subList(from, to) else emptyList()
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (rowIndex in 0 until 3) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            for (colIndex in 0 until 2) {
                                val itemIdx = rowIndex * 2 + colIndex
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (itemIdx < pageArtworks.size) {
                                        val artwork = pageArtworks[itemIdx]
                                        val progress = progressMap[artwork.storageLevelNumber]
                                        val isCompleted = progress?.completed == true
                                        val isCurrent = !isCompleted && artwork.phaseNumber == maxUnlockedPhase
                                        val isUnlocked = artwork.phaseNumber <= maxUnlockedPhase

                                        MuseumWallExhibitCell(
                                            artwork = artwork,
                                            aspectVersion = aspectVersion,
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
                            }
                        }
                    }
                }
            }

            // 3. Barra de paginação fluida (toque direto ou swipe horizontal na parede)
            if (totalPages > 1) {
                Spacer(Modifier.height(4.dp))
                GalleryPaginationBar(
                    currentPage = pagerState.currentPage,
                    totalPages = totalPages,
                    isDarkTheme = isDarkTheme,
                    surfacePillBg = surfacePillBg,
                    plaqueNumColor = plaqueNumColor,
                    onPageChange = { target ->
                        val clamped = target.coerceIn(0, totalPages - 1)
                        scope.launch { pagerState.animateScrollToPage(clamped) }
                    }
                )
            }
        }
    }
}

@Composable
private fun MuseumWallExhibitCell(
    artwork: ArtworkInfo,
    aspectVersion: Int,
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
    val thumb = if (isUnlocked) rememberArtworkThumb(artwork.drawableRes) else null
    val rawAspectRatio = remember(artwork.drawableRes, thumb, aspectVersion) {
        thumb?.aspectRatio ?: ArtworkThumbnailCache.getCachedAspectRatio(artwork.drawableRes) ?: 1.25f
    }
    val clampedAr = rawAspectRatio.coerceIn(0.65f, 2.25f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                enabled = isUnlocked,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        val captionReserve = 54.dp
        val availW = (maxWidth - 4.dp).coerceAtLeast(60.dp)
        val availH = (maxHeight - captionReserve).coerceAtLeast(52.dp)

        val borderWidth = 7.5.dp
        val innerAvailW = (availW - borderWidth * 2).coerceAtLeast(36.dp)
        val innerAvailH = (availH - borderWidth * 2).coerceAtLeast(36.dp)

        val (innerW, innerH) = if ((innerAvailW / innerAvailH) > clampedAr) {
            (innerAvailH * clampedAr) to innerAvailH
        } else {
            innerAvailW to (innerAvailW / clampedAr)
        }
        val frameW = innerW + borderWidth * 2
        val frameH = innerH + borderWidth * 2
        val plaqueW = (maxWidth - 6.dp).coerceIn(104.dp, 146.dp)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isUnlocked) {
                AtelierFrameBox(
                    isDarkTheme = isDarkTheme,
                    borderWidth = borderWidth,
                    tileEdges = false,
                    shadowElevation = if (isCurrent) 14.dp else 11.dp,
                    shadowOffsetX = 0.dp,
                    shadowOffsetY = 7.dp,
                    shadowAlpha = if (isDarkTheme) 0.76f else 0.38f,
                    contactShadowAlpha = if (isDarkTheme) 0.86f else 0.46f,
                    innerShadowStrength = 0.40f,
                    modifier = Modifier.size(width = frameW, height = frameH)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF1A1612))
                    ) {
                        if (thumb != null) {
                            Image(
                                bitmap = thumb.bitmap,
                                contentDescription = artwork.title,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(if (isCompleted) 1f else 0.94f)
                            )
                        }

                        // Reflexo suave de luz de galeria vindo do holofote superior
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(GalleryVarnishSheenBrush)
                        )
                    }
                }
            } else {
                // Obra bloqueada — mantém o formato proporcional na parede com moldura translúcida
                Box(
                    modifier = Modifier
                        .size(width = frameW, height = frameH)
                        .alpha(0.42f)
                ) {
                    AtelierFrameBox(
                        isDarkTheme = isDarkTheme,
                        borderWidth = borderWidth,
                        tileEdges = false,
                        shadowElevation = 5.dp,
                        shadowOffsetX = 0.dp,
                        shadowOffsetY = 3.dp,
                        shadowAlpha = if (isDarkTheme) 0.48f else 0.20f,
                        contactShadowAlpha = if (isDarkTheme) 0.56f else 0.26f,
                        innerShadowStrength = 0.22f,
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
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Bloqueada",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = artwork.phaseNumber.toString().padStart(2, '0'),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Mini plaquinha de latão fixa logo abaixo da moldura (sombra acelerada por hardware!)
            GalleryMiniBrassPlaque(
                title = artwork.title,
                isDarkTheme = isDarkTheme,
                enabled = isUnlocked,
                modifier = Modifier.size(width = plaqueW, height = 22.dp)
            )

            Spacer(Modifier.height(4.dp))

            // Label de nota idêntico ao atual (#1 96%, Fase X dourada na atual, texto discreto nas bloqueadas)
            when {
                isCompleted -> {
                    Surface(
                        color = surfacePillBg,
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(1.dp, colors.border),
                        shadowElevation = 1.dp,
                        modifier = Modifier.height(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${artwork.phaseNumber}",
                                style = ScorePillBaseTextStyle.copy(color = plaqueNumColor)
                            )
                            Text(
                                text = "${"%.0f".format(bestAccuracy)}%",
                                style = ScorePillBaseTextStyle.copy(color = plaquePctColor)
                            )
                        }
                    }
                }

                isCurrent -> {
                    Box(
                        modifier = Modifier
                            .height(20.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFFECD59C), Color(0xFFC8A04D))
                                )
                            )
                            .border(1.dp, Color(0xFF8C6A27), RoundedCornerShape(99.dp))
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Fase ${artwork.phaseNumber}",
                            style = ScorePillBaseTextStyle.copy(color = Color(0xFF211506))
                        )
                    }
                }

                else -> {
                    Box(
                        modifier = Modifier.height(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Fase ${artwork.phaseNumber}",
                            style = ScorePillBaseTextStyle.copy(
                                fontWeight = FontWeight.Medium,
                                color = colors.textMuted.copy(alpha = 0.78f)
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryMiniBrassPlaque(
    title: String,
    isDarkTheme: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val shadowAmbient = if (isDarkTheme) Color(0x99000000) else Color(0x451A1006)
    val shadowSpot = if (isDarkTheme) Color(0xCC000000) else Color(0x551A1006)

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.50f)
            .shadow(
                elevation = if (enabled) 3.dp else 1.dp,
                shape = RoundedCornerShape(11.dp),
                ambientColor = shadowAmbient,
                spotColor = shadowSpot
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.plaque_atelier_brass),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = if (isDarkTheme) DarkMiniBrassFilter else null,
            modifier = Modifier.fillMaxSize()
        )
        Text(
            text = title.uppercase(),
            style = MiniPlaqueTextStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 15.dp)
        )
    }
}

/**
 * Barra de paginação inteligente: suporta qualquer quantidade de páginas (ex.: 10 salas de 6 obras)
 * mantendo botões grandes, janela deslizante limpa (1 … 4 5 6 … 10) e sincronizada com o swipe.
 */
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

    val visibleSlots = remember(currentPage, totalPages) {
        if (totalPages <= 6) {
            (0 until totalPages).toList()
        } else {
            val slots = mutableListOf<Int>()
            slots.add(0)
            val start = (currentPage - 1).coerceIn(1, totalPages - 4)
            val end = (start + 2).coerceAtMost(totalPages - 2)
            if (start > 1) slots.add(-1)
            for (p in start..end) slots.add(p)
            if (end < totalPages - 2) slots.add(-1)
            slots.add(totalPages - 1)
            slots
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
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

        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            visibleSlots.forEach { slot ->
                if (slot == -1) {
                    Text(
                        text = "…",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                } else {
                    val selected = slot == currentPage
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
                                text = "${slot + 1}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF211506)
                            )
                        }
                    } else {
                        Surface(
                            onClick = { onPageChange(slot) },
                            color = surfacePillBg,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${slot + 1}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkTheme) plaqueNumColor.copy(alpha = 0.85f) else colors.textSecondary
                                )
                            }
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
