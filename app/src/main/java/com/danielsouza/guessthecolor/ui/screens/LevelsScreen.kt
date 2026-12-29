package com.danielsouza.guessthecolor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielsouza.guessthecolor.core.datalocal.LevelProgressEntity
import com.danielsouza.guessthecolor.ui.theme.GameTheme

@Composable
fun LevelsScreen(
    totalLevels: Int,
    progressMap: Map<Int, LevelProgressEntity>,
    onLevelSelected: (Int) -> Unit,
    onBack: () -> Unit
) {
    val colors = GameTheme.colors
    val maxUnlocked = (progressMap.values
        .filter { it.completed }
        .maxOfOrNull { it.levelNumber } ?: 0) + 1

    val levels = (1..totalLevels).toList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = onBack) {
                Text("‹ Voltar", fontWeight = FontWeight.Bold, color = colors.textPrimary)
            }
            Text(
                text = "Fases (1–$totalLevels)",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
        }

        Spacer(Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(levels) { level ->
                val progress = progressMap[level]
                val isUnlocked = level <= maxUnlocked
                val isCompleted = progress?.completed == true

                Surface(
                    color = if (isUnlocked) colors.surface else colors.surfaceVariant,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            width = if (isCompleted) 2.dp else 1.dp,
                            color = if (isCompleted) Color(0xFF10B981) else colors.border,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable(enabled = isUnlocked) { onLevelSelected(level) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (isUnlocked) "$level" else "🔒",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isUnlocked) colors.textPrimary else colors.textMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when {
                                isCompleted -> "${"%.0f".format(progress.bestAccuracyPercent)}%"
                                isUnlocked -> "Jogar"
                                else -> "Bloq."
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isCompleted -> Color(0xFF10B981)
                                isUnlocked -> colors.textSecondary
                                else -> colors.textMuted
                            }
                        )
                    }
                }
            }
        }
    }
}