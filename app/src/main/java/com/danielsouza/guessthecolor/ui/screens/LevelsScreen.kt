package com.danielsouza.guessthecolor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val completedCount = progressMap.values.count { it.completed }
    val maxUnlocked = (progressMap.values
        .filter { it.completed }
        .maxOfOrNull { it.levelNumber } ?: 0) + 1

    val levels = (1..totalLevels).toList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Top Bar estilo Google Material 3
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilledTonalIconButton(
                onClick = onBack,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colors.surfaceVariant,
                    contentColor = colors.textPrimary
                ),
                shape = CircleShape
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
            }
            Column {
                Text(
                    text = "Fases",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "$completedCount de $totalLevels concluídas",
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(levels) { level ->
                val progress = progressMap[level]
                val isUnlocked = level <= maxUnlocked
                val isCompleted = progress?.completed == true

                Surface(
                    onClick = { if (isUnlocked) onLevelSelected(level) },
                    enabled = isUnlocked,
                    color = if (isUnlocked) colors.surface else colors.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.aspectRatio(1f)
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Concluída",
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(18.dp).align(Alignment.TopEnd)
                            )
                        }

                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (isUnlocked) {
                                Text(
                                    text = "$level",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (isCompleted) "${"%.0f".format(progress.bestAccuracyPercent)}%" else "Jogar",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCompleted) Color(0xFF10B981) else colors.textSecondary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Bloqueada",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}