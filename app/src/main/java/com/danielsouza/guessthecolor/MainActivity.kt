package com.danielsouza.guessthecolor

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowCompat
import com.danielsouza.guessthecolor.core.catalog.ArtPeriodId
import com.danielsouza.guessthecolor.core.catalog.ArtworkCatalog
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
import com.danielsouza.guessthecolor.gameplay.GamePlayMode
import com.danielsouza.guessthecolor.gameplay.GameplayController
import com.danielsouza.guessthecolor.gameplay.GameplayScreen
import com.danielsouza.guessthecolor.ui.screens.LevelsScreen
import com.danielsouza.guessthecolor.ui.screens.MenuScreen
import com.danielsouza.guessthecolor.ui.screens.RankingScreen
import com.danielsouza.guessthecolor.ui.screens.SplashScreen
import com.danielsouza.guessthecolor.ui.screens.StoryPeriodsScreen
import com.danielsouza.guessthecolor.ui.theme.GameTheme
import com.danielsouza.guessthecolor.ui.theme.GuessTheColorGameTheme
import kotlinx.coroutines.launch

private sealed interface AppScreen {
    val depth: Int

    data object Menu : AppScreen { override val depth = 0 }
    data object StoryPeriods : AppScreen { override val depth = 1 }
    data object Ranking : AppScreen { override val depth = 1 }
    data class PeriodLevels(val period: ArtPeriodId, val savedPage: Int? = null) : AppScreen { override val depth = 2 }
    data class Gameplay(val mode: GamePlayMode, val period: ArtPeriodId? = null) : AppScreen {
        override val depth = 3
    }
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

                val controllerRef = remember { arrayOfNulls<GameplayController>(1) }
                val gameplayController = remember {
                    val mixer = SubtractiveColorMixer()
                    val resultSink = object : RoundResultSink {
                        override suspend fun submitResult(round: RoundConfig, result: MixResult) {
                            val activeMode = controllerRef[0]?.uiState?.value?.mode ?: GamePlayMode.STORY
                            if (activeMode == GamePlayMode.STORY) {
                                repository.recordLevelResult(
                                    levelNumber = round.levelNumber,
                                    accuracyPercent = result.accuracyPercent,
                                    score = result.score,
                                    passed = result.passed
                                )
                            }
                            if (result.passed) {
                                repository.saveScore(
                                    MatchScoreRecord(
                                        modeId = if (activeMode == GamePlayMode.MULTIPLAYER) {
                                            "multiplayer"
                                        } else {
                                            round.modeConfig.modeId
                                        },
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
                        appContext = applicationContext,
                        roundSource = LocalBaselineRoundSource(mixer),
                        mixer = mixer,
                        accuracyCalculator = CieLabAccuracyCalculator(),
                        scoringStrategy = TimeFloorScoringStrategy(),
                        scope = scope,
                        resultSink = resultSink
                    ).also { controllerRef[0] = it }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(GameTheme.colors.background)
                ) {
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
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = {
                                    val next = !isDarkTheme
                                    darkThemeOverride = next
                                    prefs.edit().putBoolean("dark_theme", next).apply()
                                },
                                onStoryModeClick = {
                                    scope.launch { refreshData() }
                                    currentScreen = AppScreen.StoryPeriods
                                },
                                onMultiplayerClick = {
                                    gameplayController.loadMultiplayerRound()
                                    currentScreen = AppScreen.Gameplay(GamePlayMode.MULTIPLAYER)
                                },
                                onRankingClick = {
                                    scope.launch { refreshData() }
                                    currentScreen = AppScreen.Ranking
                                }
                            )

                            AppScreen.StoryPeriods -> {
                                BackHandler { currentScreen = AppScreen.Menu }
                                StoryPeriodsScreen(
                                    progressMap = progressMap,
                                    onPeriodSelected = { period ->
                                        scope.launch { refreshData() }
                                        currentScreen = AppScreen.PeriodLevels(period)
                                    },
                                    onBack = { currentScreen = AppScreen.Menu }
                                )
                            }

                            is AppScreen.PeriodLevels -> {
                                BackHandler { currentScreen = AppScreen.StoryPeriods }
                                LevelsScreen(
                                    period = screen.period,
                                    artworks = ArtworkCatalog.storyArtworksByPeriod(screen.period),
                                    progressMap = progressMap,
                                    savedPage = screen.savedPage,
                                    onArtworkSelected = { artwork ->
                                        gameplayController.loadStoryArtwork(artwork)
                                        currentScreen = AppScreen.Gameplay(
                                            mode = GamePlayMode.STORY,
                                            period = screen.period
                                        )
                                    },
                                    onBack = { currentScreen = AppScreen.StoryPeriods }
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
                                val exitAction = {
                                    scope.launch { refreshData() }
                                    currentScreen = if (screen.mode == GamePlayMode.STORY && screen.period != null) {
                                        val lastPhase = gameplayController.uiState.value.artwork?.phaseNumber
                                        val returnPage = lastPhase?.let { (it - 1).coerceAtLeast(0) / com.danielsouza.guessthecolor.ui.screens.LEVELS_PAGE_SIZE }
                                        AppScreen.PeriodLevels(screen.period, savedPage = returnPage)
                                    } else {
                                        AppScreen.Menu
                                    }
                                }
                                BackHandler(onBack = exitAction)
                                GameplayScreen(
                                    controller = gameplayController,
                                    onBackToMenu = exitAction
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
