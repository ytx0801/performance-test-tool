package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface BenchmarkDao {
    @Query("SELECT * FROM benchmark_sessions ORDER BY endedAtMs DESC")
    fun getAllSessions(): Flow<List<BenchmarkSessionEntity>>

    @Query("SELECT * FROM benchmark_sessions WHERE id = :sessionId LIMIT 1")
    fun getSessionById(sessionId: Long): Flow<BenchmarkSessionEntity?>

    @Query("SELECT * FROM telemetry_samples WHERE sessionId = :sessionId ORDER BY elapsedMs ASC")
    fun getSamplesForSession(sessionId: Long): Flow<List<TelemetrySampleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: BenchmarkSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSamples(samples: List<TelemetrySampleEntity>)

    @Transaction
    suspend fun insertSessionWithSamples(
        session: BenchmarkSessionEntity,
        samples: List<TelemetrySampleEntity>,
    ): Long {
        val id = insertSession(session)
        if (samples.isNotEmpty()) {
            insertSamples(samples.map { it.copy(sessionId = id) })
        }
        return id
    }

    @Query("DELETE FROM benchmark_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)
}
