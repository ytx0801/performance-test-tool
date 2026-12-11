package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "benchmark_sessions")
data class BenchmarkSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val gameName: String,
    val startedAtMs: Long,
    val endedAtMs: Long,
    val durationMs: Long,
    val targetFps: Int,
    val sampleIntervalMs: Long,
    val sampleCount: Int,
    val avgFps: Float,
    val minFps: Float,
    val maxFps: Float,
    val fps1PercentLow: Float,
    val fpsStabilityPercent: Float,
    val avgFrameTimeMs: Float,
    val totalJankCount: Int,
    val avgCpuPercent: Float,
    val peakCpuPercent: Float,
    val avgGpuPercent: Float,
    val peakGpuPercent: Float,
    val avgBatteryTempC: Float,
    val peakBatteryTempC: Float,
    val peakCpuTempC: Float,
    val tempRiseC: Float,
    val avgRamPercent: Float,
    val peakRamMb: Long,
    val avgPowerWatts: Float,
    val peakPowerWatts: Float,
    val overallScore: Int,
    val grade: String,
    val diagnosisSummary: String,
    val deviceModel: String,
    val socName: String,
    val gpuRenderer: String,
    val refreshRateHz: Float,
)

@Entity(
    tableName = "telemetry_samples",
    foreignKeys = [
        ForeignKey(
            entity = BenchmarkSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["sessionId"])],
)
data class TelemetrySampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val elapsedMs: Long,
    val fps: Float,
    val frameTimeMs: Float,
    val cpuUsagePercent: Float,
    val cpuFreqMhz: Int,
    val gpuUsagePercent: Float,
    val batteryTempCelsius: Float,
    val cpuTempCelsius: Float,
    val ramUsedMb: Long,
    val ramUsagePercent: Float,
    val powerWatts: Float,
    val jankCount: Int,
)
