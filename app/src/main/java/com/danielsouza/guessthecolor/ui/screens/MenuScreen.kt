package com.danielsouza.guessthecolor.ui.screens

import androidx.compose.foundation.background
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

@Composable
fun MenuScreen(
    nextUnlockedLevel: Int,
    onPlayClick: () -> Unit,
    onLevelsClick: () -> Unit,
    onRankingClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F9FC))
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(16.dp))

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
                color = Color(0xFF0F172A)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Misture as tintas e acerte o tom",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF64748B)
            )
        }

        // Botões principais
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onPlayClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)),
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
                    containerColor = Color.White,
                    contentColor = Color(0xFF0F172A)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Selecionar Fase", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            FilledTonalButton(
                onClick = onRankingClick,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0F172A)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Ranking Geral", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        Text(
            text = "MVP v1.0 · Offline",
            fontSize = 11.sp,
            color = Color(0xFF94A3B8)
        )
    }
}