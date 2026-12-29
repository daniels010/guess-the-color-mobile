package com.danielsouza.guessthecolor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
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
        // Topo: chip tonal limpo para alternar tema (sem borda dura)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            FilledTonalButton(
                onClick = onToggleTheme,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.surfaceVariant,
                    contentColor = colors.textPrimary
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Alternar tema",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isDarkTheme) "Claro" else "Escuro",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Hero central: emblema das cores puras Material + tipografia expressiva
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.padding(bottom = 22.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFFE53935)))
                    Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFFFDD835)))
                    Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFF1E88E5)))
                }
            }

            Text(
                text = "Guess The Color",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Misture as tintas e acerte o tom exato",
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = colors.textSecondary
            )
        }

        // Botões pílula Material 3 Expressive com ícones vetoriais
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
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(58.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Jogar · Fase $nextUnlockedLevel",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = onLevelsClick,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.surface,
                        contentColor = colors.textPrimary
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Fases", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }

                FilledTonalButton(
                    onClick = onRankingClick,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.surface,
                        contentColor = colors.textPrimary
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Ranking", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Text(
            text = "v1.0 · Modo Clássico",
            fontSize = 12.sp,
            color = colors.textMuted
        )
    }
}