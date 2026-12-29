package com.danielsouza.guessthecolor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import com.danielsouza.guessthecolor.ui.theme.GameTheme

@Composable
fun MenuScreen(
    nextUnlockedLevel: Int,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onPlayClick: () -> Unit,
    onLevelsClick: () -> Unit,
    onRankingClick: () -> Unit
) {
    val colors = GameTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Topo com botão de alternar Claro / Escuro
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, colors.border, RoundedCornerShape(999.dp))
                    .clickable(onClick = onToggleTheme)
            ) {
                Text(
                    text = if (isDarkTheme) "☀️ Modo Claro" else "🌙 Modo Escuro",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // Identidade visual com as 3 primárias flat
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFE53935)))
                Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFFDD835)))
                Box(Modifier.size(28.dp).clip(CircleShape).background(Color(0xFF1E88E5)))
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Guess The Color",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Misture as tintas e acerte o tom",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textSecondary
            )
        }

        // Botões principais
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onPlayClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAction,
                    contentColor = colors.onPrimaryAction
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text(
                    text = "Jogar (Fase $nextUnlockedLevel)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            FilledTonalButton(
                onClick = onLevelsClick,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.surface,
                    contentColor = colors.textPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            ) {
                Text("Selecionar Fase", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            FilledTonalButton(
                onClick = onRankingClick,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.surface,
                    contentColor = colors.textPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            ) {
                Text("Ranking Geral", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        Text(
            text = "MVP v1.0 · Offline",
            fontSize = 11.sp,
            color = colors.textMuted
        )
    }
}