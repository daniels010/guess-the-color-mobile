package com.danielsouza.guessthecolor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowCompat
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
import com.danielsouza.guessthecolor.ui.screens.SplashScreen
import com.danielsouza.guessthecolor.ui.theme.GameTheme
import com.danielsouza.guessthecolor.ui.theme.GuessTheColorGameTheme
import kotlinx.coroutines.launch
import android.os.Build
import androidx.activity.SystemBarStyle

private sealed interface AppScreen {
    val depth: Int

    data object Menu : AppScreen { override val depth = 0 }
    data object Levels : AppScreen { override val depth = 1 }
    data object Ranking : AppScreen { override val depth = 1 }
    data class Gameplay(val levelNumber: Int) : AppScreen { override val depth = 2 }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        val repository = LocalGameRepository.create(applicationContext)
        val prefs = getSharedPreferences("game_settings", MODE_PRIVATE)

        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkThemeOverride by remember {
                mutableStateOf(
                    if (prefs.contains("dark_theme")) prefs.getBoolean("dark_theme", false) else null
                )
            }
            val isDarkTheme = darkThemeOverride ?: systemDark
            var showSplash by rememberSaveable { mutableStateOf(true) }

            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                val lightSystemBars = if (showSplash) true else !isDarkTheme
                controller.isAppearanceLightStatusBars = lightSystemBars
                controller.isAppearanceLightNavigationBars = lightSystemBars
            }

            GuessTheColorGameTheme(darkTheme = isDarkTheme) {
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

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(GameTheme.colors.background)
                ) {
                    // Fundo de tela de linho global (troca suave entre Claro e Escuro)
                    Crossfade(
                        targetState = isDarkTheme,
                        animationSpec = tween(durationMillis = 350),
                        label = "canvas_theme_bg"
                    ) { dark ->
                        Image(
                            painter = painterResource(
                                id = if (dark) R.drawable.canvas_dark_bg else R.drawable.splash_linen_bg
                            ),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Transição Material 3 Shared Axis X deslizando sobre o linho fixo
                    AnimatedContent(
                        targetState = currentScreen,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            val goingForward = targetState.depth >= initialState.depth
                            val specSlide = tween<androidx.compose.ui.unit.IntOffset>(
                                durationMillis = 300,
                                easing = FastOutSlowInEasing
                            )
                            if (goingForward) {
                                (slideInHorizontally(specSlide) { it / 6 } + fadeIn(tween(240)))
                                    .togetherWith(slideOutHorizontally(specSlide) { -it / 6 } + fadeOut(tween(180)))
                            } else {
                                (slideInHorizontally(specSlide) { -it / 6 } + fadeIn(tween(240)))
                                    .togetherWith(slideOutHorizontally(specSlide) { it / 6 } + fadeOut(tween(180)))
                            }
                        },
                        label = "screen_transition"
                    ) { screen ->
                        when (screen) {
                            AppScreen.Menu -> MenuScreen(
                                nextUnlockedLevel = nextUnlockedLevel,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = {
                                    val next = !isDarkTheme
                                    darkThemeOverride = next
                                    prefs.edit().putBoolean("dark_theme", next).apply()
                                },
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

                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(animationSpec = tween(durationMillis = 420))
                    ) {
                        SplashScreen(
                            onFinished = { showSplash = false }
                        )
                    }
                }
            }
        }
    }
}