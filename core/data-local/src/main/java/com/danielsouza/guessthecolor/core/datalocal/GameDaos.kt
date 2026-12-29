package com.danielsouza.guessthecolor.core.datalocal

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface MatchScoreDao {
    @Insert
    suspend fun insert(entity: MatchScoreEntity)

    @Query("SELECT * FROM match_scores ORDER BY score DESC, playedAtEpochMillis DESC LIMIT :limit")
    suspend fun getTopScores(limit: Int): List<MatchScoreEntity>
}

@Dao
interface LevelProgressDao {
    @Query("SELECT * FROM level_progress ORDER BY levelNumber ASC")
    suspend fun getAllProgress(): List<LevelProgressEntity>

    @Query("SELECT * FROM level_progress WHERE levelNumber = :levelNumber LIMIT 1")
    suspend fun getProgress(levelNumber: Int): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LevelProgressEntity)
}