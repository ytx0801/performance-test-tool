package com.example.data

import com.example.telemetry.DeviceHardwareInfo
import com.example.telemetry.ReportAnalyzer
import com.example.telemetry.TelemetrySamplePoint
import kotlinx.coroutines.flow.Flow

class BenchmarkRepository(private val dao: BenchmarkDao) {

    val allSessions: Flow<List<BenchmarkSessionEntity>> = dao.getAllSessions()

    fun getSession(sessionId: Long): Flow<BenchmarkSessionEntity?> =
        dao.getSessionById(sessionId)

    fun getSamples(sessionId: Long): Flow<List<TelemetrySampleEntity>> =
        dao.getSamplesForSession(sessionId)

    suspend fun saveCompletedSession(
        gameName: String,
        startedAtMs: Long,
        endedAtMs: Long,
        targetFps: Int,
        sampleIntervalMs: Long,
        hardwareInfo: DeviceHardwareInfo,
        samples: List<TelemetrySamplePoint>,
    ): Long {
        val durationMs = (endedAtMs - startedAtMs).coerceAtLeast(1000L)
        val analyzed = ReportAnalyzer.analyze(
            samples = samples,
            targetFps = targetFps,
            durationMs = durationMs,
        )

        val sessionEntity = BenchmarkSessionEntity(
            gameName = gameName.ifBlank { "游戏性能测试" },
            startedAtMs = startedAtMs,
            endedAtMs = endedAtMs,
            durationMs = durationMs,
            targetFps = targetFps,
            sampleIntervalMs = sampleIntervalMs,
            sampleCount = analyzed.sampleCount,
            avgFps = analyzed.avgFps,
            minFps = analyzed.minFps,
            maxFps = analyzed.maxFps,
            fps1PercentLow = analyzed.fps1PercentLow,
            fpsStabilityPercent = analyzed.fpsStabilityPercent,
            avgFrameTimeMs = analyzed.avgFrameTimeMs,
            totalJankCount = analyzed.totalJankCount,
            avgCpuPercent = analyzed.avgCpuPercent,
            peakCpuPercent = analyzed.peakCpuPercent,
            avgGpuPercent = analyzed.avgGpuPercent,
            peakGpuPercent = analyzed.peakGpuPercent,
            avgBatteryTempC = analyzed.avgBatteryTempC,
            peakBatteryTempC = analyzed.peakBatteryTempC,
            peakCpuTempC = analyzed.peakCpuTempC,
            tempRiseC = analyzed.tempRiseC,
            avgRamPercent = analyzed.avgRamPercent,
            peakRamMb = analyzed.peakRamMb,
            avgPowerWatts = analyzed.avgPowerWatts,
            peakPowerWatts = analyzed.peakPowerWatts,
            overallScore = analyzed.overallScore,
            grade = analyzed.grade,
            diagnosisSummary = analyzed.diagnosisSummary,
            deviceModel = "${hardwareInfo.manufacturer} ${hardwareInfo.deviceModel}".trim(),
            socName = hardwareInfo.socName,
            gpuRenderer = hardwareInfo.gpuRenderer,
            refreshRateHz = hardwareInfo.refreshRateHz,
        )

        val sampleEntities = samples.map { pt ->
            TelemetrySampleEntity(
                sessionId = 0L,
                elapsedMs = pt.elapsedMs,
                fps = pt.fps,
                frameTimeMs = pt.frameTimeMs,
                cpuUsagePercent = pt.cpuUsagePercent,
                cpuFreqMhz = pt.cpuFreqMhz,
                gpuUsagePercent = pt.gpuUsagePercent,
                batteryTempCelsius = pt.batteryTempCelsius,
                cpuTempCelsius = pt.cpuTempCelsius,
                ramUsedMb = pt.ramUsedMb,
                ramUsagePercent = pt.ramUsagePercent,
                powerWatts = pt.powerWatts,
                jankCount = pt.jankCount,
            )
        }

        return dao.insertSessionWithSamples(sessionEntity, sampleEntities)
    }

    suspend fun deleteSession(sessionId: Long) {
        dao.deleteSessionById(sessionId)
    }
}
