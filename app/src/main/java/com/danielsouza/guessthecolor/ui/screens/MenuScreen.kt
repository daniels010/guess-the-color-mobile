package com.danielsouza.guessthecolor.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danielsouza.guessthecolor.R
import com.danielsouza.guessthecolor.ui.components.AtelierFrameBox
import com.danielsouza.guessthecolor.ui.components.AtelierFramedButton
import com.danielsouza.guessthecolor.ui.components.AtelierHangingWire
import com.danielsouza.guessthecolor.ui.components.AtelierMuseumPlaque
import com.danielsouza.guessthecolor.ui.theme.GameTheme
import androidx.compose.foundation.layout.offset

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
    val goldAccent = if (isDarkTheme) Color(0xFFDFC27B) else Color(0xFFC5A154)
    val passePartout = Color(0xFFFAF6EE)
    val vrDepth = 0.65f

    val playBrush = if (isDarkTheme) {
        Brush.verticalGradient(listOf(Color(0xFFF5EFE2), Color(0xFFE6DCC6)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF292521), Color(0xFF171512)))
    }
    val playTextColor = if (isDarkTheme) Color(0xFF141312) else Color(0xFFFAF6EE)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                // Iluminação sutil de galeria (sem desfoque)
                val spotColor = if (isDarkTheme) Color(0x1AFFE8B4) else Color(0x36FFF7E0)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(spotColor, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.30f),
                        radius = size.width * 0.85f
                    )
                )
                val bottomShade = if (isDarkTheme) 0.34f else 0.16f
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = if (isDarkTheme) 0.08f else 0.03f),
                            0.35f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = bottomShade)
                        )
                    )
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Topo: alternador Claro / Escuro
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onToggleTheme,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.surface.copy(alpha = 0.92f),
                        contentColor = colors.textPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Alternar tema",
                        tint = goldAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isDarkTheme) "Claro" else "Escuro",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // 2º PLANO: Obra exposta na parede + Plaquinha de Museu (Latão Escovado 85%)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    val wallScale = 1f - (vrDepth * 0.045f)
                    scaleX = wallScale
                    scaleY = wallScale
                }
            ) {
                AtelierHangingWire(isDarkTheme = isDarkTheme)

                AtelierFrameBox(
                    isDarkTheme = isDarkTheme,
                    borderWidth = 15.dp,
                    tileEdges = false,
                    shadowElevation = 11.dp,
                    shadowOffsetX = 0.dp,
                    shadowOffsetY = 6.5.dp,
                    shadowAlpha = if (isDarkTheme) 0.72f else 0.36f,
                    contactShadowAlpha = if (isDarkTheme) 0.85f else 0.50f,
                    innerShadowStrength = 0.45f,
                    modifier = Modifier.size(154.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(passePartout)
                            .padding(4.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_paint_tube),
                            contentDescription = "Guess The Color",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                AtelierMuseumPlaque(
                    title = "Guess The Color",
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier
                        .width(138.dp)
                        .offset(x = 0.7.dp)
                )
            }

            // 1º PLANO: Botões flutuando à frente da parede (estáticos, 100% nítidos)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val hudScale = 1f + (vrDepth * 0.025f)
                        scaleX = hudScale
                        scaleY = hudScale
                    },
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AtelierFramedButton(
                    onClick = onPlayClick,
                    isDarkTheme = isDarkTheme,
                    borderWidth = 8.5.dp,
                    shadowElevation = 23.dp,
                    shadowOffsetY = 14.dp,
                    innerShadowStrength = 0.44f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(playBrush),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = playTextColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Jogar · Fase $nextUnlockedLevel",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = playTextColor
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    AtelierFramedButton(
                        onClick = onLevelsClick,
                        isDarkTheme = isDarkTheme,
                        borderWidth = 8.5.dp,
                        shadowElevation = 20.dp,
                        shadowOffsetY = 12.dp,
                        innerShadowStrength = 0.28f,
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.surface.copy(alpha = 0.94f)),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = null,
                                tint = goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "Fases",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                        }
                    }

                    AtelierFramedButton(
                        onClick = onRankingClick,
                        isDarkTheme = isDarkTheme,
                        borderWidth = 8.5.dp,
                        shadowElevation = 20.dp,
                        shadowOffsetY = 12.dp,
                        innerShadowStrength = 0.28f,
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.surface.copy(alpha = 0.94f)),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "Ranking",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            // Rodapé discreto
            Text(
                text = "v1.0 · Ateliê Clássico",
                fontSize = 11.sp,
                color = colors.textMuted
            )
        }
    }
}