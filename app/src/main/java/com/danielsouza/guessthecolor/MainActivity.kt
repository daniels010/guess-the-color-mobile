package com.danielsouza.guessthecolor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.danielsouza.guessthecolor.core.engine.CieLabAccuracyCalculator
import com.danielsouza.guessthecolor.core.engine.LocalBaselineRoundSource
import com.danielsouza.guessthecolor.core.engine.SubtractiveColorMixer
import com.danielsouza.guessthecolor.core.engine.TimeFloorScoringStrategy
import com.danielsouza.guessthecolor.gameplay.GameplayController
import com.danielsouza.guessthecolor.gameplay.GameplayScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                val scope = rememberCoroutineScope()
                val controller = remember {
                    val mixer = SubtractiveColorMixer()
                    GameplayController(
                        roundSource = LocalBaselineRoundSource(mixer),
                        mixer = mixer,
                        accuracyCalculator = CieLabAccuracyCalculator(),
                        scoringStrategy = TimeFloorScoringStrategy(),
                        scope = scope
                    )
                }
                GameplayScreen(controller = controller)
            }
        }
    }
}