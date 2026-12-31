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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielsouza.guessthecolor.core.domain.model.MatchScoreRecord
import com.danielsouza.guessthecolor.ui.components.AtelierFrameBox
import com.danielsouza.guessthecolor.ui.theme.GameTheme

private enum class RankingTab { GERAL, POR_FASE }

@Composable
fun RankingScreen(
    scores: List<MatchScoreRecord>,
    onBack: () -> Unit,
    isDarkTheme: Boolean = GameTheme.colors.background.luminance() < 0.5f
) {
    val colors = GameTheme.colors
    var activeTab by remember { mutableStateOf(RankingTab.GERAL) }

    val plaqueNumColor = if (isDarkTheme) Color(0xFFEDD59B) else Color(0xFF6E5118)
    val plaquePctColor = if (isDarkTheme) Color(0xFFD4B161) else Color(0xFFAE822B)
    val surfacePillBg = if (isDarkTheme) Color(0xE6191817) else Color(0xEEFAF6EE)

    val generalScores = remember(scores) {
        scores.sortedByDescending { it.score }
    }
    val byLevelScores = remember(scores) {
        scores
            .groupBy { it.levelNumber }
            .mapValues { (_, list) -> list.maxBy { it.score } }
            .values
            .sortedBy { it.levelNumber }
    }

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
            // Cabeçalho com Plaquinha de Latão perfeitamente centralizada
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
                    title = "Quadro de Honra",
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier
                        .size(width = 164.dp, height = 32.dp)
                        .align(Alignment.Center)
                )

                Surface(
                    color = surfacePillBg,
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 2.dp,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = plaquePctColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = when {
                                scores.isEmpty() -> "0 pts"
                                activeTab == RankingTab.GERAL -> "Top ${generalScores.size.coerceAtMost(10)}"
                                else -> "${byLevelScores.size}/15"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = plaqueNumColor
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (scores.isEmpty()) {
                RankingEmptyState(
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Abas Geral / Por Fase
                Surface(
                    color = surfacePillBg.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RankingTabButton(
                            label = "Geral",
                            selected = activeTab == RankingTab.GERAL,
                            isDarkTheme = isDarkTheme,
                            onClick = { activeTab = RankingTab.GERAL },
                            modifier = Modifier.weight(1f)
                        )
                        RankingTabButton(
                            label = "Por Fase",
                            selected = activeTab == RankingTab.POR_FASE,
                            isDarkTheme = isDarkTheme,
                            onClick = { activeTab = RankingTab.POR_FASE },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (activeTab == RankingTab.GERAL) {
                    val hasFullPodium = generalScores.size >= 3
                    val listRecords = if (hasFullPodium) generalScores.drop(3) else generalScores

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (hasFullPodium) {
                            item(key = "podium") {
                                RankingPodiumRow(
                                    first = generalScores[0],
                                    second = generalScores[1],
                                    third = generalScores[2],
                                    isDarkTheme = isDarkTheme,
                                    plaqueNumColor = plaqueNumColor,
                                    plaquePctColor = plaquePctColor,
                                    surfacePillBg = surfacePillBg
                                )
                            }
                            if (listRecords.isNotEmpty()) {
                                item(key = "caption_geral") {
                                    RankingListCaption(
                                        left = "DEMAIS OBRAS",
                                        right = "PONTUAÇÃO"
                                    )
                                }
                            }
                        } else {
                            item(key = "caption_short") {
                                RankingListCaption(
                                    left = "MELHORES PARTIDAS",
                                    right = "PONTUAÇÃO"
                                )
                            }
                        }

                        itemsIndexed(listRecords) { idx, record ->
                            val rank = if (hasFullPodium) idx + 4 else idx + 1
                            RankingRecordRow(
                                positionLabel = "${rank}º",
                                rankNumber = rank,
                                showMedalTint = !hasFullPodium,
                                record = record,
                                plaqueNumColor = plaqueNumColor,
                                plaquePctColor = plaquePctColor,
                                surfacePillBg = surfacePillBg
                            )
                        }
                    }
                } else {
                    val bestScore = byLevelScores.maxOf { it.score }
                    val avgAcc = byLevelScores.map { it.accuracyPercent }.average()
                    val masteries = byLevelScores.count { it.accuracyPercent >= 90f }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(key = "summary_by_level") {
                            AtelierFrameBox(
                                isDarkTheme = isDarkTheme,
                                borderWidth = 5.5.dp,
                                shadowElevation = 8.dp,
                                shadowOffsetX = 0.dp,
                                shadowOffsetY = 4.dp,
                                shadowAlpha = if (isDarkTheme) 0.65f else 0.28f,
                                innerShadowStrength = 0.30f,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(surfacePillBg)
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SummaryStatCol(formatPoints(bestScore), "Recorde", plaqueNumColor)
                                    SummaryStatCol("${"%.0f".format(avgAcc)}%", "Média", plaqueNumColor)
                                    SummaryStatCol("$masteries", "Maestrias", plaqueNumColor)
                                }
                            }
                        }

                        item(key = "caption_by_level") {
                            Spacer(Modifier.height(4.dp))
                            RankingListCaption(
                                left = "MELHOR MARCA POR FASE",
                                right = "PONTUAÇÃO"
                            )
                        }

                        itemsIndexed(byLevelScores, key = { _, r -> "lvl_${r.levelNumber}" }) { _, record ->
                            RankingRecordRow(
                                positionLabel = "#${record.levelNumber}",
                                rankNumber = record.levelNumber,
                                showMedalTint = false,
                                record = record,
                                plaqueNumColor = plaqueNumColor,
                                plaquePctColor = plaquePctColor,
                                surfacePillBg = surfacePillBg
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankingTabButton(
    label: String,
    selected: Boolean,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeGradient = if (isDarkTheme) {
        Brush.verticalGradient(listOf(Color(0xFFD7BC79), Color(0xFFA57D2E)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFECD59C), Color(0xFFC8A04D)))
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .then(if (selected) Modifier.background(activeGradient) else Modifier)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) Color(0xFF231708) else GameTheme.colors.textSecondary
        )
    }
}

@Composable
private fun RankingPodiumRow(
    first: MatchScoreRecord,
    second: MatchScoreRecord,
    third: MatchScoreRecord,
    isDarkTheme: Boolean,
    plaqueNumColor: Color,
    plaquePctColor: Color,
    surfacePillBg: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        PodiumExhibitCard(
            rank = 2,
            record = second,
            isDarkTheme = isDarkTheme,
            plaqueNumColor = plaqueNumColor,
            plaquePctColor = plaquePctColor,
            surfacePillBg = surfacePillBg,
            modifier = Modifier.weight(1f)
        )
        PodiumExhibitCard(
            rank = 1,
            record = first,
            isDarkTheme = isDarkTheme,
            plaqueNumColor = plaqueNumColor,
            plaquePctColor = plaquePctColor,
            surfacePillBg = surfacePillBg,
            modifier = Modifier.weight(1.16f)
        )
        PodiumExhibitCard(
            rank = 3,
            record = third,
            isDarkTheme = isDarkTheme,
            plaqueNumColor = plaqueNumColor,
            plaquePctColor = plaquePctColor,
            surfacePillBg = surfacePillBg,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PodiumExhibitCard(
    rank: Int,
    record: MatchScoreRecord,
    isDarkTheme: Boolean,
    plaqueNumColor: Color,
    plaquePctColor: Color,
    surfacePillBg: Color,
    modifier: Modifier = Modifier
) {
    val (medalBrush, medalBorder, medalText) = when (rank) {
        1 -> Triple(
            Brush.verticalGradient(listOf(Color(0xFFF5DF9D), Color(0xFFC4973C))),
            Color(0xFF8A641C),
            Color(0xFF241705)
        )
        2 -> Triple(
            Brush.verticalGradient(listOf(Color(0xFFECEEF0), Color(0xFFB7BCC2))),
            Color(0xFF7D838A),
            Color(0xFF232629)
        )
        else -> Triple(
            Brush.verticalGradient(listOf(Color(0xFFE5B893), Color(0xFFAE7448))),
            Color(0xFF7B4C28),
            Color(0xFF261408)
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(medalBrush)
                .border(1.dp, medalBorder, RoundedCornerShape(99.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = "${rank}º lugar",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = medalText
            )
        }

        Spacer(Modifier.height(5.dp))

        AtelierFrameBox(
            isDarkTheme = isDarkTheme,
            borderWidth = 5.5.dp,
            shadowElevation = if (rank == 1) 12.dp else 8.dp,
            shadowOffsetX = 0.dp,
            shadowOffsetY = if (rank == 1) 6.dp else 4.dp,
            shadowAlpha = if (isDarkTheme) 0.70f else 0.34f,
            innerShadowStrength = 0.36f,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFAF6EE))
                    .padding(4.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(3.dp))
                        .background(galleryLevelColor(record.levelNumber))
                        .padding(bottom = 4.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color(0x8F14100C))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "Fase ${record.levelNumber}",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Surface(
            color = surfacePillBg,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, GameTheme.colors.border),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(
                    text = formatPoints(record.score),
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = plaqueNumColor
                )
                Text(
                    text = "${"%.0f".format(record.accuracyPercent)}% · ${record.remainingSeconds}s",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = plaquePctColor
                )
            }
        }
    }
}

@Composable
private fun RankingRecordRow(
    positionLabel: String,
    rankNumber: Int,
    showMedalTint: Boolean,
    record: MatchScoreRecord,
    plaqueNumColor: Color,
    plaquePctColor: Color,
    surfacePillBg: Color
) {
    val colors = GameTheme.colors

    Surface(
        color = surfacePillBg,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val badgeBg = when {
                showMedalTint && rankNumber == 1 -> Color(0xFFE5C470)
                showMedalTint && rankNumber == 2 -> Color(0xFFC9CDD1)
                showMedalTint && rankNumber == 3 -> Color(0xFFD19B70)
                else -> Color(0x1FAE822B)
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(badgeBg)
                    .border(1.dp, Color(0x4DAE822B), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = positionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (showMedalTint && rankNumber <= 3) Color(0xFF231708) else plaqueNumColor
                )
            }

            // Mini quadrinho com passe-partout da cor da fase
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFFAF6EE))
                    .border(1.5.dp, Color(0xFFB59247), RoundedCornerShape(6.dp))
                    .padding(2.5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(3.dp))
                        .background(galleryLevelColor(record.levelNumber))
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Fase ${record.levelNumber}",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    if (record.accuracyPercent >= 90f) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Maestria",
                            tint = plaquePctColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${"%.0f".format(record.accuracyPercent)}% ",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = plaquePctColor
                    )
                    Text(
                        text = "precisão · ${record.remainingSeconds}s restantes",
                        fontSize = 11.sp,
                        color = colors.textSecondary
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatPoints(record.score),
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = plaqueNumColor
                )
                Text(
                    text = "pts",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textMuted
                )
            }
        }
    }
}

@Composable
private fun SummaryStatCol(value: String, label: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = GameTheme.colors.textSecondary
        )
    }
}

@Composable
private fun RankingListCaption(left: String, right: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = left,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = GameTheme.colors.textSecondary
        )
        Text(
            text = right,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = GameTheme.colors.textSecondary
        )
    }
}

@Composable
private fun RankingEmptyState(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = GameTheme.colors
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AtelierFrameBox(
            isDarkTheme = isDarkTheme,
            borderWidth = 5.5.dp,
            shadowElevation = 10.dp,
            shadowOffsetX = 0.dp,
            shadowOffsetY = 5.dp,
            shadowAlpha = if (isDarkTheme) 0.65f else 0.30f,
            modifier = Modifier.size(116.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFAF6EE))
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFAE822B),
                    modifier = Modifier.size(38.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Galeria ainda vazia",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Conclua sua primeira fase com pelo menos 70% de precisão para eternizar sua obra no Quadro de Honra.",
            fontSize = 13.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

private fun formatPoints(score: Int): String = "%,d".format(score).replace(',', '.')