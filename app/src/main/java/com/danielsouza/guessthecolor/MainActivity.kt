package com.danielsouza.guessthecolor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import com.danielsouza.guessthecolor.core.datalocal.LevelProgressEntity
import com.danielsouza.guessthecolor.core.datalocal.LocalGameRepository
import com.danielsouza.guessthecolor.core.domain.contract.RoundResultSink
import com.danielsouza.guessthecolor.core.domain.model.MatchScoreRecord
import com.danielsouza.guessthecolor.core.domain.model.MixResult
import com.danielsouza.guessthecolor.core.domain.model.RoundConfig
import com.danielsouza.guessthecolor.core.engine.CieLabAccuracyCalculator
import com.danielsouza.guessthecolor.core.engine.LocalBaselineRoundSource
import com.danielsouza.guessthecolor.core.engine.SubtractiveColorMixer
import com.danielsouza.guessthecolor.core.engine.TimeFloorScoringStrategy
import com.danielsouza.guessthecolor.gameplay.GameplayController
import com.danielsouza.guessthecolor.gameplay.GameplayScreen
import com.danielsouza.guessthecolor.ui.screens.LevelsScreen
import com.danielsouza.guessthecolor.ui.screens.MenuScreen
import com.danielsouza.guessthecolor.ui.screens.RankingScreen
import kotlinx.coroutines.launch

private sealed interface AppScreen {
    data object Menu : AppScreen
    data object Levels : AppScreen
    data object Ranking : AppScreen
    data class Gameplay(val levelNumber: Int) : AppScreen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = LocalGameRepository.create(applicationContext)

        setContent {
            MaterialTheme {
                val scope = rememberCoroutineScope()
                var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Menu) }
                var progressMap by remember { mutableStateOf(emptyMap<Int, LevelProgressEntity>()) }
                var topScores by remember { mutableStateOf(emptyList<MatchScoreRecord>()) }

                suspend fun refreshData() {
                    progressMap = repository.getAllLevelProgress().associateBy { it.levelNumber }
                    topScores = repository.getTopScores(limit = 50)
                }

                LaunchedEffect(Unit) { refreshData() }

                val controller = remember {
                    val mixer = SubtractiveColorMixer()
                    val resultSink = object : RoundResultSink {
                        override suspend fun submitResult(round: RoundConfig, result: MixResult) {
                            repository.recordLevelResult(
                                levelNumber = round.levelNumber,
                                accuracyPercent = result.accuracyPercent,
                                score = result.score,
                                passed = result.passed
                            )
                            if (result.passed) {
                                repository.saveScore(
                                    MatchScoreRecord(
                                        modeId = round.modeConfig.modeId,
                                        levelNumber = round.levelNumber,
                                        accuracyPercent = result.accuracyPercent,
                                        remainingSeconds = result.remainingSeconds,
                                        score = result.score,
                                        playedAtEpochMillis = System.currentTimeMillis()
                                    )
                                )
                            }
                            refreshData()
                        }
                    }
                    GameplayController(
                        roundSource = LocalBaselineRoundSource(mixer),
                        mixer = mixer,
                        accuracyCalculator = CieLabAccuracyCalculator(),
                        scoringStrategy = TimeFloorScoringStrategy(),
                        scope = scope,
                        resultSink = resultSink
                    )
                }

                val nextUnlockedLevel = ((progressMap.values
                    .filter { it.completed }
                    .maxOfOrNull { it.levelNumber } ?: 0) + 1).coerceAtMost(15)

                when (currentScreen) {
                    AppScreen.Menu -> MenuScreen(
                        nextUnlockedLevel = nextUnlockedLevel,
                        onPlayClick = {
                            controller.loadLevel(nextUnlockedLevel)
                            currentScreen = AppScreen.Gameplay(nextUnlockedLevel)
                        },
                        onLevelsClick = {
                            scope.launch { refreshData() }
                            currentScreen = AppScreen.Levels
                        },
                        onRankingClick = {
                            scope.launch { refreshData() }
                            currentScreen = AppScreen.Ranking
                        }
                    )

                    AppScreen.Levels -> {
                        BackHandler { currentScreen = AppScreen.Menu }
                        LevelsScreen(
                            totalLevels = 15,
                            progressMap = progressMap,
                            onLevelSelected = { level ->
                                controller.loadLevel(level)
                                currentScreen = AppScreen.Gameplay(level)
                            },
                            onBack = { currentScreen = AppScreen.Menu }
                        )
                    }

                    AppScreen.Ranking -> {
                        BackHandler { currentScreen = AppScreen.Menu }
                        RankingScreen(
                            scores = topScores,
                            onBack = { currentScreen = AppScreen.Menu }
                        )
                    }

                    is AppScreen.Gameplay -> {
                        BackHandler {
                            scope.launch { refreshData() }
                            currentScreen = AppScreen.Menu
                        }
                        GameplayScreen(
                            controller = controller,
                            onBackToMenu = {
                                scope.launch { refreshData() }
                                currentScreen = AppScreen.Menu
                            }
                        )
                    }
                }
            }
        }
    }
}