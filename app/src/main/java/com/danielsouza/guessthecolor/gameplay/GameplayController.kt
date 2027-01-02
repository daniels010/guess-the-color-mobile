package com.danielsouza.guessthecolor.gameplay

import android.content.Context
import com.danielsouza.guessthecolor.core.catalog.ArtworkCatalog
import com.danielsouza.guessthecolor.core.catalog.ArtworkInfo
import com.danielsouza.guessthecolor.core.domain.contract.ColorAccuracyStrategy
import com.danielsouza.guessthecolor.core.domain.contract.ColorMixingStrategy
import com.danielsouza.guessthecolor.core.domain.contract.RoundResultSink
import com.danielsouza.guessthecolor.core.domain.contract.RoundSource
import com.danielsouza.guessthecolor.core.domain.contract.ScoringStrategy
import com.danielsouza.guessthecolor.core.domain.model.ColorRgb
import com.danielsouza.guessthecolor.core.domain.model.MixResult
import com.danielsouza.guessthecolor.core.domain.model.RoundConfig
import com.danielsouza.guessthecolor.core.engine.ArtworkColorSampler
import com.danielsouza.guessthecolor.core.engine.SampledArtworkColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class GamePlayMode {
    STORY,
    MULTIPLAYER
}

sealed interface GameplayPhase {
    data object Selecting : GameplayPhase
    data class Mixing(val previewMixedColor: ColorRgb) : GameplayPhase
    data class Finished(val result: MixResult, val timedOutEmpty: Boolean = false) : GameplayPhase
}

data class GameplayUiState(
    val mode: GamePlayMode = GamePlayMode.STORY,
    val artwork: ArtworkInfo? = null,
    val sampledPoint: SampledArtworkColor? = null,
    val hasNextRound: Boolean = false,
    val round: RoundConfig? = null,
    val totalRounds: Int = 60,
    val phase: GameplayPhase = GameplayPhase.Selecting,
    val selectedSwatchId: String = "red",
    val entries: Map<String, Int> = emptyMap(),
    val isDragging: Boolean = false,
    val draftPercent: Int = 0,
    val remainingSeconds: Int = 60,
    val potentialMaxScore: Int = 10_000
) {
    val totalPoured: Int get() = entries.values.sum()
    val canConfirm: Boolean get() = phase is GameplayPhase.Selecting && totalPoured > 0
}

class GameplayController(
    private val appContext: Context,
    private val roundSource: RoundSource,
    private val mixer: ColorMixingStrategy,
    private val accuracyCalculator: ColorAccuracyStrategy,
    private val scoringStrategy: ScoringStrategy,
    private val scope: CoroutineScope,
    private val resultSink: RoundResultSink? = null
) {
    private val _uiState = MutableStateFlow(GameplayUiState())
    val uiState: StateFlow<GameplayUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var mixJob: Job? = null
    @Volatile
    private var isTimerPaused: Boolean = false

    fun setTimerPaused(paused: Boolean) {
        isTimerPaused = paused
    }
    private val recentMultiplayerIds = ArrayDeque<String>()

    fun loadStoryArtwork(
        artwork: ArtworkInfo,
        seed: Long = (artwork.id.hashCode().toLong() * 31L) + artwork.phaseNumber
    ) {
        timerJob?.cancel()
        mixJob?.cancel()
        scope.launch {
            val baseRound = roundSource.getRound(1) ?: return@launch
            val sampled = withContext(Dispatchers.Default) {
                ArtworkColorSampler.sample(appContext, artwork.drawableRes, seed)
            }
            val storyRound = baseRound.copy(
                levelNumber = artwork.storageLevelNumber,
                title = artwork.title,
                targetColor = sampled.color
            )
            val palette = storyRound.modeConfig.palette
            val limit = storyRound.modeConfig.timeLimitSeconds
            val periodArtworks = ArtworkCatalog.storyArtworksByPeriod(artwork.period)

            _uiState.value = GameplayUiState(
                mode = GamePlayMode.STORY,
                artwork = artwork,
                sampledPoint = sampled,
                hasNextRound = ArtworkCatalog.findNextInPeriod(artwork) != null,
                round = storyRound,
                totalRounds = periodArtworks.size,
                phase = GameplayPhase.Selecting,
                selectedSwatchId = palette.first().id,
                entries = palette.associate { it.id to 0 },
                isDragging = false,
                draftPercent = 0,
                remainingSeconds = limit,
                potentialMaxScore = scoringStrategy.calculateScore(
                    100.0, limit, limit, storyRound.modeConfig.maxBaseScore
                )
            )
            startTimer()
        }
    }

    /**
     * Sorteia uma obra aleatória do catálogo global (evitando repetições recentes)
     * e sorteia + valida um pixel determinístico a partir da seed.
     */
    fun loadMultiplayerRound(seed: Long = System.currentTimeMillis()) {
        timerJob?.cancel()
        mixJob?.cancel()
        scope.launch {
            val pool = ArtworkCatalog.multiplayerPool()
            if (pool.isEmpty()) return@launch

            val candidates = pool.filterNot { it.id in recentMultiplayerIds }.ifEmpty { pool }
            val rng = Random(seed)
            val artwork = candidates[rng.nextInt(candidates.size)]

            recentMultiplayerIds.addLast(artwork.id)
            while (recentMultiplayerIds.size > minOf(12, pool.size - 1)) {
                recentMultiplayerIds.removeFirst()
            }

            val baseRound = roundSource.getRound(1) ?: return@launch
            val sampled = withContext(Dispatchers.Default) {
                ArtworkColorSampler.sample(appContext, artwork.drawableRes, seed xor 0x5A17L)
            }
            val mpRound = baseRound.copy(
                levelNumber = artwork.storageLevelNumber,
                title = artwork.title,
                targetColor = sampled.color
            )
            val palette = mpRound.modeConfig.palette
            val limit = mpRound.modeConfig.timeLimitSeconds

            _uiState.value = GameplayUiState(
                mode = GamePlayMode.MULTIPLAYER,
                artwork = artwork,
                sampledPoint = sampled,
                hasNextRound = true,
                round = mpRound,
                totalRounds = pool.size,
                phase = GameplayPhase.Selecting,
                selectedSwatchId = palette.first().id,
                entries = palette.associate { it.id to 0 },
                isDragging = false,
                draftPercent = 0,
                remainingSeconds = limit,
                potentialMaxScore = scoringStrategy.calculateScore(
                    100.0, limit, limit, mpRound.modeConfig.maxBaseScore
                )
            )
            startTimer()
        }
    }

    fun retryCurrentRound() {
        val current = _uiState.value
        val artwork = current.artwork
        when {
            current.mode == GamePlayMode.STORY && artwork != null -> {
                loadStoryArtwork(artwork)
            }
            current.mode == GamePlayMode.MULTIPLAYER && artwork != null -> {
                // Tenta de novo na mesma obra com novo pixel validado
                loadStoryArtworkAsMultiplayerRetry(artwork)
            }
            else -> loadMultiplayerRound()
        }
    }

    private fun loadStoryArtworkAsMultiplayerRetry(artwork: ArtworkInfo) {
        timerJob?.cancel()
        mixJob?.cancel()
        scope.launch {
            val baseRound = roundSource.getRound(1) ?: return@launch
            val sampled = withContext(Dispatchers.Default) {
                ArtworkColorSampler.sample(appContext, artwork.drawableRes, System.currentTimeMillis())
            }
            val mpRound = baseRound.copy(
                levelNumber = artwork.storageLevelNumber,
                title = artwork.title,
                targetColor = sampled.color
            )
            val palette = mpRound.modeConfig.palette
            val limit = mpRound.modeConfig.timeLimitSeconds

            _uiState.value = GameplayUiState(
                mode = GamePlayMode.MULTIPLAYER,
                artwork = artwork,
                sampledPoint = sampled,
                hasNextRound = true,
                round = mpRound,
                totalRounds = ArtworkCatalog.multiplayerPool().size,
                phase = GameplayPhase.Selecting,
                selectedSwatchId = palette.first().id,
                entries = palette.associate { it.id to 0 },
                isDragging = false,
                draftPercent = 0,
                remainingSeconds = limit,
                potentialMaxScore = scoringStrategy.calculateScore(
                    100.0, limit, limit, mpRound.modeConfig.maxBaseScore
                )
            )
            startTimer()
        }
    }

    fun loadNextRound() {
        val current = _uiState.value
        if (current.mode == GamePlayMode.MULTIPLAYER) {
            loadMultiplayerRound()
        } else {
            val next = current.artwork?.let { ArtworkCatalog.findNextInPeriod(it) }
            if (next != null) {
                loadStoryArtwork(next)
            }
        }
    }

    fun selectSwatch(swatchId: String) {
        if (_uiState.value.phase !is GameplayPhase.Selecting) return
        _uiState.update { it.copy(selectedSwatchId = swatchId) }
    }

    fun startDrag() {
        val current = _uiState.value
        if (current.phase !is GameplayPhase.Selecting) return
        val startVal = current.entries[current.selectedSwatchId] ?: 0
        _uiState.update { it.copy(isDragging = true, draftPercent = startVal) }
    }

    fun updateDragPercent(percent: Int) {
        if (_uiState.value.phase !is GameplayPhase.Selecting) return
        _uiState.update { it.copy(draftPercent = percent.coerceIn(0, 100)) }
    }

    fun commitDrag() {
        val current = _uiState.value
        if (!current.isDragging || current.phase !is GameplayPhase.Selecting) return
        val updated = current.entries.toMutableMap().apply {
            put(current.selectedSwatchId, current.draftPercent)
        }
        _uiState.update { it.copy(entries = updated, isDragging = false) }
    }

    fun cancelDrag() {
        _uiState.update { it.copy(isDragging = false) }
    }

    fun clearTube() {
        val current = _uiState.value
        if (current.phase !is GameplayPhase.Selecting) return
        val zeroed = current.entries.keys.associateWith { 0 }
        _uiState.update { it.copy(entries = zeroed, draftPercent = 0, isDragging = false) }
    }

    fun confirmMix() {
        val current = _uiState.value
        val round = current.round ?: return
        if (current.phase !is GameplayPhase.Selecting || current.totalPoured == 0) return

        timerJob?.cancel()
        mixJob?.cancel()

        val swatchMap = round.modeConfig.palette.associateWith { current.entries[it.id] ?: 0 }
        val mixedColor = mixer.mix(swatchMap)
        val accuracy = accuracyCalculator.calculateAccuracyPercent(round.targetColor, mixedColor)
        val passed = accuracy >= round.modeConfig.passThresholdPercent
        val score = if (passed) {
            scoringStrategy.calculateScore(
                accuracyPercent = accuracy,
                remainingSeconds = current.remainingSeconds,
                timeLimitSeconds = round.modeConfig.timeLimitSeconds,
                maxBaseScore = round.modeConfig.maxBaseScore
            )
        } else 0

        val result = MixResult(
            mixedColor = mixedColor,
            accuracyPercent = accuracy,
            passed = passed,
            score = score,
            remainingSeconds = current.remainingSeconds
        )
        scope.launch {
            resultSink?.submitResult(round, result)
        }

        _uiState.update { it.copy(phase = GameplayPhase.Mixing(mixedColor), isDragging = false) }

        mixJob?.cancel()
        mixJob = scope.launch {
            delay(1200L)
            _uiState.update { it.copy(phase = GameplayPhase.Finished(result)) }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        mixJob?.cancel()
        timerJob = scope.launch {
            while (true) {
                delay(1000L)
                if (isTimerPaused) continue
                val current = _uiState.value
                val round = current.round ?: break
                if (current.phase !is GameplayPhase.Selecting) break

                val nextSec = (current.remainingSeconds - 1).coerceAtLeast(0)
                val maxPts = scoringStrategy.calculateScore(
                    100.0, nextSec, round.modeConfig.timeLimitSeconds, round.modeConfig.maxBaseScore
                )
                _uiState.update { it.copy(remainingSeconds = nextSec, potentialMaxScore = maxPts) }

                if (nextSec == 0) {
                    if (current.totalPoured > 0) {
                        confirmMix()
                    } else {
                        _uiState.update {
                            it.copy(
                                phase = GameplayPhase.Finished(
                                    result = MixResult(ColorRgb(255, 255, 255), 0.0, false, 0, 0),
                                    timedOutEmpty = true
                                )
                            )
                        }
                    }
                    break
                }
            }
        }
    }
}
