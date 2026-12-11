package com.example

import com.example.telemetry.ReportAnalyzer
import com.example.telemetry.TelemetrySamplePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportAnalyzerTest {

    @Test
    fun `analyze steady 60fps session yields grade S and high stability`() {
        val samples = (1..20).map { sec ->
            TelemetrySamplePoint(
                elapsedMs = sec * 1000L,
                fps = 59.5f + (sec % 2) * 0.5f,
                frameTimeMs = 16.7f,
                cpuUsagePercent = 42f,
                cpuFreqMhz = 1800,
                gpuUsagePercent = 54f,
                batteryTempCelsius = 34.5f + sec * 0.05f,
                cpuTempCelsius = 40.0f,
                ramUsedMb = 4200L,
                ramUsagePercent = 52f,
                powerWatts = 3.2f,
                jankCount = 0,
            )
        }

        val result = ReportAnalyzer.analyze(
            samples = samples,
            targetFps = 60,
            durationMs = 20_000L,
        )

        assertEquals("S", result.grade)
        assertTrue(result.overallScore >= 90)
        assertTrue(result.fpsStabilityPercent >= 95f)
        assertTrue(result.fps1PercentLow >= 59f)
        assertEquals(0, result.totalJankCount)
    }

    @Test
    fun `analyze thermal throttling session detects temperature rise and fps drop`() {
        val samples = (1..20).map { sec ->
            val fps = if (sec <= 10) 58f else 41f
            val temp = 37f + sec * 0.4f
            TelemetrySamplePoint(
                elapsedMs = sec * 1000L,
                fps = fps,
                frameTimeMs = 1000f / fps,
                cpuUsagePercent = 82f,
                cpuFreqMhz = 2200,
                gpuUsagePercent = 85f,
                batteryTempCelsius = temp,
                cpuTempCelsius = temp + 6f,
                ramUsedMb = 5100L,
                ramUsagePercent = 65f,
                powerWatts = 5.6f,
                jankCount = if (sec > 10) 2 else 0,
            )
        }

        val result = ReportAnalyzer.analyze(
            samples = samples,
            targetFps = 60,
            durationMs = 20_000L,
        )

        assertTrue(result.peakBatteryTempC >= 44f)
        assertTrue(result.diagnosisSummary.contains("温控降频"))
        assertTrue(result.totalJankCount == 20)
    }

    @Test
    fun `analyze empty samples returns safe grade D`() {
        val result = ReportAnalyzer.analyze(
            samples = emptyList(),
            targetFps = 60,
            durationMs = 1000L,
        )
        assertEquals("D", result.grade)
        assertEquals(0, result.sampleCount)
        assertEquals(0, result.overallScore)
    }
}
