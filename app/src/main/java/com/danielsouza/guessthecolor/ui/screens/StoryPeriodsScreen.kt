package com.danielsouza.guessthecolor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielsouza.guessthecolor.core.catalog.ArtPeriodId
import com.danielsouza.guessthecolor.core.catalog.ArtworkCatalog
import com.danielsouza.guessthecolor.core.datalocal.LevelProgressEntity
import com.danielsouza.guessthecolor.ui.components.AtelierFrameBox
import com.danielsouza.guessthecolor.ui.theme.GameTheme

@Composable
fun StoryPeriodsScreen(
    progressMap: Map<Int, LevelProgressEntity>,
    onPeriodSelected: (ArtPeriodId) -> Unit,
    onBack: () -> Unit,
    isDarkTheme: Boolean = GameTheme.colors.background.luminance() < 0.5f
) {
    val colors = GameTheme.colors
    val periods = ArtworkCatalog.periods()
    val surfacePillBg = if (isDarkTheme) Color(0xE6191817) else Color(0xEEFAF6EE)
    val accentGold = if (isDarkTheme) Color(0xFFEDD59B) else Color(0xFF6E5118)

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
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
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
            // Cabeçalho
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
            ) {
                Surface(
                    onClick = onBack,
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
                    title = "Modo História",
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier
                        .size(width = 164.dp, height = 32.dp)
                        .align(Alignment.Center)
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Escolha um período artístico para explorar suas obras",
                fontSize = 12.5.sp,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(Modifier.height(12.dp))

            // Lista rolável de cards horizontais largos e compactos
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(periods, key = { it.id }) { period ->
                    val artworks = ArtworkCatalog.storyArtworksByPeriod(period)
                    val available = artworks.isNotEmpty()
                    val completedCount = artworks.count { art ->
                        progressMap[art.storageLevelNumber]?.completed == true
                    }

                    PeriodBannerCard(
                        period = period,
                        available = available,
                        completedCount = completedCount,
                        totalCount = artworks.size,
                        isDarkTheme = isDarkTheme,
                        accentGold = accentGold,
                        onClick = { if (available) onPeriodSelected(period) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodBannerCard(
    period: ArtPeriodId,
    available: Boolean,
    completedCount: Int,
    totalCount: Int,
    isDarkTheme: Boolean,
    accentGold: Color,
    onClick: () -> Unit
) {
    val colors = GameTheme.colors
    val cardBg = if (isDarkTheme) {
        Brush.horizontalGradient(
            listOf(Color(0xF0201C18), Color(0xF028221B))
        )
    } else {
        Brush.horizontalGradient(
            listOf(Color(0xF7FAF6EE), Color(0xF7F1E7D5))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (available) 1f else 0.52f)
            .clickable(enabled = available, onClick = onClick)
    ) {
        AtelierFrameBox(
            isDarkTheme = isDarkTheme,
            borderWidth = 6.dp,
            shadowElevation = if (available) 12.dp else 4.dp,
            shadowOffsetX = 0.dp,
            shadowOffsetY = if (available) 6.dp else 2.dp,
            shadowAlpha = if (isDarkTheme) 0.70f else if (available) 0.32f else 0.16f,
            innerShadowStrength = if (available) 0.34f else 0.18f,
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .background(cardBg)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Faixa vertical com a paleta simbólica do período
                Column(
                    modifier = Modifier
                        .width(12.dp)
                        .height(58.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(0.8.dp, Color.Black.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                ) {
                    period.paletteColors.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .background(Color(argb))
                        )
                    }
                }

                // Título, época e descrição
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = period.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = period.eraLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentGold
                        )
                    }

                    Text(
                        text = period.subtitle,
                        fontSize = 11.5.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (available) {
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(colors.border.copy(alpha = 0.6f))
                            ) {
                                val pct = (completedCount.toFloat() / totalCount.coerceAtLeast(1)).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(pct)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFC59B43))
                                )
                            }
                            Text(
                                text = "$completedCount/$totalCount",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = accentGold
                            )
                        }
                    }
                }

                // Direita: seta dourada ou pílula "Em breve"
                if (available) {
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
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                            contentDescription = "Abrir ${period.displayName}",
                            tint = Color(0xFF211506),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (isDarkTheme) Color(0xAA191612) else Color(0xCCEDE4D3),
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "Em breve",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
