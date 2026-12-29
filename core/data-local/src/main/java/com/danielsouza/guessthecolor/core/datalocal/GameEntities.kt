package com.danielsouza.guessthecolor.core.datalocal

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "match_scores")
data class MatchScoreEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val modeId: String,
    val levelNumber: Int,
    val accuracyPercent: Double,
    val remainingSeconds: Int,
    val score: Int,
    val playedAtEpochMillis: Long
)

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey
    val levelNumber: Int,
    val bestAccuracyPercent: Double,
    val bestScore: Int,
    val completed: Boolean
)