package com.danielsouza.guessthecolor.gameplay

import com.danielsouza.guessthecolor.core.domain.contract.ColorAccuracyStrategy
import com.danielsouza.guessthecolor.core.domain.contract.ColorMixingStrategy
import com.danielsouza.guessthecolor.core.domain.contract.RoundSource
import com.danielsouza.guessthecolor.core.domain.contract.ScoringStrategy
import com.danielsouza.guessthecolor.core.domain.model.ColorRgb
import com.danielsouza.guessthecolor.core.domain.model.MixResult
import com.danielsouza.guessthecolor.core.domain.model.RoundConfig
import com.danielsouza.guessthecolor.core.domain.contract.RoundResultSink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


sealed interface GameplayPhase {
    data object Selecting : GameplayPhase
    data class Mixing(val previewMixedColor: ColorRgb) : GameplayPhase
    data class Finished(val result: MixResult, val timedOutEmpty: Boolean = false) : GameplayPhase
}

data class GameplayUiState(
    val round: RoundConfig? = null,
    val totalRounds: Int = 15,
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

    init {
        loadLevel(1)
    }

    fun loadLevel(levelNumber: Int) {
        timerJob?.cancel()
        scope.launch {
            val total = roundSource.getTotalRounds()
            val clamped = levelNumber.coerceIn(1, total)
            val round = roundSource.getRound(clamped) ?: return@launch
            val palette = round.modeConfig.palette
            val initialEntries = palette.associate { it.id to 0 }
            val limit = round.modeConfig.timeLimitSeconds

            _uiState.value = GameplayUiState(
                round = round,
                totalRounds = total,
                phase = GameplayPhase.Selecting,
                selectedSwatchId = palette.first().id,
                entries = initialEntries,
                isDragging = false,
                draftPercent = 0,
                remainingSeconds = limit,
                potentialMaxScore = scoringStrategy.calculateScore(
                    100.0, limit, limit, round.modeConfig.maxBaseScore
                )
            )
            startTimer()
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

        scope.launch {
            delay(1200L)
            _uiState.update { it.copy(phase = GameplayPhase.Finished(result)) }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (true) {
                delay(1000L)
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