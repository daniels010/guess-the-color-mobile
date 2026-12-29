package com.danielsouza.guessthecolor.core.datalocal

import com.danielsouza.guessthecolor.core.domain.contract.RankingRepository
import com.danielsouza.guessthecolor.core.domain.model.MatchScoreRecord
import android.content.Context
class LocalGameRepository(
    private val matchScoreDao: MatchScoreDao,
    private val levelProgressDao: LevelProgressDao
) : RankingRepository {

    override suspend fun getTopScores(limit: Int): List<MatchScoreRecord> {
        return matchScoreDao.getTopScores(limit).map { entity ->
            MatchScoreRecord(
                id = entity.id,
                modeId = entity.modeId,
                levelNumber = entity.levelNumber,
                accuracyPercent = entity.accuracyPercent,
                remainingSeconds = entity.remainingSeconds,
                score = entity.score,
                playedAtEpochMillis = entity.playedAtEpochMillis
            )
        }

    }

    override suspend fun saveScore(record: MatchScoreRecord) {
        matchScoreDao.insert(
            MatchScoreEntity(
                modeId = record.modeId,
                levelNumber = record.levelNumber,
                accuracyPercent = record.accuracyPercent,
                remainingSeconds = record.remainingSeconds,
                score = record.score,
                playedAtEpochMillis = record.playedAtEpochMillis
            )
        )
    }

    suspend fun getAllLevelProgress(): List<LevelProgressEntity> {
        return levelProgressDao.getAllProgress()
    }

    suspend fun recordLevelResult(
        levelNumber: Int,
        accuracyPercent: Double,
        score: Int,
        passed: Boolean
    ) {
        val existing = levelProgressDao.getProgress(levelNumber)
        val bestAccuracy = maxOf(existing?.bestAccuracyPercent ?: 0.0, accuracyPercent)
        val bestScore = maxOf(existing?.bestScore ?: 0, score)
        val isCompleted = (existing?.completed == true) || passed

        levelProgressDao.upsert(
            LevelProgressEntity(
                levelNumber = levelNumber,
                bestAccuracyPercent = bestAccuracy,
                bestScore = bestScore,
                completed = isCompleted
            )
        )
    }
    companion object {
        fun create(context: Context): LocalGameRepository {
            val db = GameDatabase.getInstance(context)
            return LocalGameRepository(db.matchScoreDao(), db.levelProgressDao())
        }
    }
}