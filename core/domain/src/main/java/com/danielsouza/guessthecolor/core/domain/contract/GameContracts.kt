package com.danielsouza.guessthecolor.core.domain.contract

import com.danielsouza.guessthecolor.core.domain.model.ColorRgb
import com.danielsouza.guessthecolor.core.domain.model.ColorSwatch
import com.danielsouza.guessthecolor.core.domain.model.MatchScoreRecord
import com.danielsouza.guessthecolor.core.domain.model.MixResult
import com.danielsouza.guessthecolor.core.domain.model.RoundConfig

interface ColorMixingStrategy {
    fun mix(entries: Map<ColorSwatch, Int>): ColorRgb
}

interface ColorAccuracyStrategy {
    fun calculateAccuracyPercent(target: ColorRgb, actual: ColorRgb): Double
}

interface ScoringStrategy {
    fun calculateScore(
        accuracyPercent: Double,
        remainingSeconds: Int,
        timeLimitSeconds: Int,
        maxBaseScore: Int
    ): Int
}

interface RoundSource {
    suspend fun getRound(levelNumber: Int): RoundConfig?
    suspend fun getTotalRounds(): Int
}

interface RoundResultSink {
    suspend fun submitResult(round: RoundConfig, result: MixResult)
}

interface RankingRepository {
    suspend fun getTopScores(limit: Int = 50): List<MatchScoreRecord>
    suspend fun saveScore(record: MatchScoreRecord)
}