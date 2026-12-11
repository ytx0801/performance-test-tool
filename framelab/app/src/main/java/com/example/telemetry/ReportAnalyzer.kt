package com.example.telemetry

import kotlin.math.roundToInt
import kotlin.math.sqrt

data class AnalyzedReportMetrics(
    val durationMs: Long,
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
)

object ReportAnalyzer {

    fun analyze(
        samples: List<TelemetrySamplePoint>,
        targetFps: Int,
        durationMs: Long,
    ): AnalyzedReportMetrics {
        if (samples.isEmpty()) {
            return AnalyzedReportMetrics(
                durationMs = durationMs,
                sampleCount = 0,
                avgFps = 0f,
                minFps = 0f,
                maxFps = 0f,
                fps1PercentLow = 0f,
                fpsStabilityPercent = 0f,
                avgFrameTimeMs = 0f,
                totalJankCount = 0,
                avgCpuPercent = 0f,
                peakCpuPercent = 0f,
                avgGpuPercent = 0f,
                peakGpuPercent = 0f,
                avgBatteryTempC = 0f,
                peakBatteryTempC = 0f,
                peakCpuTempC = 0f,
                tempRiseC = 0f,
                avgRamPercent = 0f,
                peakRamMb = 0L,
                avgPowerWatts = 0f,
                peakPowerWatts = 0f,
                overallScore = 0,
                grade = "D",
                diagnosisSummary = "未采集到有效样本数据，请确保监控开启后持续运行至少数秒。",
            )
        }

        val fpsList = samples.map { it.fps }
        val sortedFps = fpsList.sorted()
        val lowCount = maxOf(1, (sortedFps.size * 0.05).roundToInt())
        val fps1PercentLow = sortedFps.take(lowCount).average().toFloat()

        val avgFps = fpsList.average().toFloat()
        val minFps = sortedFps.first()
        val maxFps = sortedFps.last()

        val targetThreshold = (targetFps * 0.90f).coerceAtLeast(25f)
        val stableSamples = fpsList.count { it >= targetThreshold }
        val fpsRatioStability = (stableSamples.toFloat() / fpsList.size.toFloat()) * 100f

        val meanFps = avgFps.toDouble()
        val variance = fpsList.map { (it - meanFps) * (it - meanFps) }.average()
        val stdDev = sqrt(variance).toFloat()
        val smoothnessPenalty = (stdDev * 1.8f).coerceAtMost(35f)
        val fpsStabilityPercent = ((fpsRatioStability * 0.7f) + ((100f - smoothnessPenalty) * 0.3f))
            .coerceIn(0f, 100f)

        val avgFrameTimeMs = samples.map { it.frameTimeMs }.average().toFloat()
        val totalJankCount = samples.sumOf { it.jankCount }

        val avgCpuPercent = samples.map { it.cpuUsagePercent }.average().toFloat()
        val peakCpuPercent = samples.maxOf { it.cpuUsagePercent }

        val avgGpuPercent = samples.map { it.gpuUsagePercent }.average().toFloat()
        val peakGpuPercent = samples.maxOf { it.gpuUsagePercent }

        val avgBatteryTempC = samples.map { it.batteryTempCelsius }.average().toFloat()
        val peakBatteryTempC = samples.maxOf { it.batteryTempCelsius }
        val peakCpuTempC = samples.maxOf { it.cpuTempCelsius }
        val tempRiseC = (samples.last().batteryTempCelsius - samples.first().batteryTempCelsius)

        val avgRamPercent = samples.map { it.ramUsagePercent }.average().toFloat()
        val peakRamMb = samples.maxOf { it.ramUsedMb }

        val nonZeroPower = samples.map { it.powerWatts }.filter { it > 0.05f }
        val avgPowerWatts = if (nonZeroPower.isNotEmpty()) nonZeroPower.average().toFloat() else 0f
        val peakPowerWatts = samples.maxOf { it.powerWatts }

        // Overall 0..100 performance score
        val fpsAchievement = ((avgFps / targetFps.toFloat().coerceAtLeast(30f)) * 100f).coerceIn(0f, 100f)
        val thermalPenalty = ((peakBatteryTempC - 39f).coerceAtLeast(0f) * 3.0f).coerceAtMost(20f)
        val jankPerMin = if (durationMs > 0L) totalJankCount / (durationMs / 60_000f).coerceAtLeast(0.25f) else 0f
        val jankPenalty = (jankPerMin * 0.8f).coerceAtMost(20f)

        val overallScore = (fpsAchievement * 0.50f + fpsStabilityPercent * 0.50f - thermalPenalty - jankPenalty)
            .roundToInt()
            .coerceIn(0, 100)

        val grade = when {
            overallScore >= 90 -> "S"
            overallScore >= 80 -> "A"
            overallScore >= 68 -> "B"
            overallScore >= 52 -> "C"
            else -> "D"
        }

        val diagnosis = buildDiagnosis(
            samples = samples,
            targetFps = targetFps,
            avgFps = avgFps,
            fps1PercentLow = fps1PercentLow,
            totalJankCount = totalJankCount,
            avgCpuPercent = avgCpuPercent,
            avgGpuPercent = avgGpuPercent,
            peakBatteryTempC = peakBatteryTempC,
            tempRiseC = tempRiseC,
        )

        return AnalyzedReportMetrics(
            durationMs = durationMs,
            sampleCount = samples.size,
            avgFps = round1(avgFps),
            minFps = round1(minFps),
            maxFps = round1(maxFps),
            fps1PercentLow = round1(fps1PercentLow),
            fpsStabilityPercent = round1(fpsStabilityPercent),
            avgFrameTimeMs = round2(avgFrameTimeMs),
            totalJankCount = totalJankCount,
            avgCpuPercent = round1(avgCpuPercent),
            peakCpuPercent = round1(peakCpuPercent),
            avgGpuPercent = round1(avgGpuPercent),
            peakGpuPercent = round1(peakGpuPercent),
            avgBatteryTempC = round1(avgBatteryTempC),
            peakBatteryTempC = round1(peakBatteryTempC),
            peakCpuTempC = round1(peakCpuTempC),
            tempRiseC = round1(tempRiseC),
            avgRamPercent = round1(avgRamPercent),
            peakRamMb = peakRamMb,
            avgPowerWatts = round2(avgPowerWatts),
            peakPowerWatts = round2(peakPowerWatts),
            overallScore = overallScore,
            grade = grade,
            diagnosisSummary = diagnosis,
        )
    }

    private fun buildDiagnosis(
        samples: List<TelemetrySamplePoint>,
        targetFps: Int,
        avgFps: Float,
        fps1PercentLow: Float,
        totalJankCount: Int,
        avgCpuPercent: Float,
        avgGpuPercent: Float,
        peakBatteryTempC: Float,
        tempRiseC: Float,
    ): String {
        val parts = mutableListOf<String>()

        if (avgFps >= targetFps * 0.94f && fps1PercentLow >= targetFps * 0.80f) {
            parts += "帧率接近满帧（均值 ${round1(avgFps)} FPS，1% Low ${round1(fps1PercentLow)} FPS），画面输出流畅稳定。"
        } else if (avgFps >= targetFps * 0.78f) {
            parts += "平均帧率 ${round1(avgFps)} FPS 表现良好，但 1% Low 降至 ${round1(fps1PercentLow)} FPS，复杂场景存在轻微掉帧。"
        } else {
            parts += "平均帧率 ${round1(avgFps)} FPS 低于目标 ${targetFps} FPS，建议适当降低画质或渲染分辨率。"
        }

        if (samples.size >= 6) {
            val mid = samples.size / 2
            val firstHalfFps = samples.take(mid).map { it.fps }.average()
            val secondHalfFps = samples.drop(mid).map { it.fps }.average()
            if (peakBatteryTempC >= 42.0f && secondHalfFps < firstHalfFps - 4.0) {
                parts += "监测到温控降频迹象：机身峰值温度达 ${round1(peakBatteryTempC)}°C，后半程帧率下滑明显，建议开启散热背夹。"
            } else if (peakBatteryTempC >= 41.0f) {
                parts += "机身峰值温度 ${round1(peakBatteryTempC)}°C（温升 ${round1(tempRiseC)}°C），散热负载较高但尚未触发大幅锁帧。"
            } else {
                parts += "温控表现优异，峰值电池温度仅 ${round1(peakBatteryTempC)}°C，无明显热降频。"
            }
        }

        if (avgCpuPercent > 75f && avgGpuPercent < 65f) {
            parts += "CPU 平均负载 ${round1(avgCpuPercent)}% 偏高，当前场景偏 CPU 逻辑/物理运算瓶颈。"
        } else if (avgGpuPercent > 78f) {
            parts += "GPU 渲染压力较高（均值 ${round1(avgGpuPercent)}%），可尝试下调阴影或抗锯齿等级。"
        }

        if (totalJankCount > 0) {
            parts += "测试期间共捕获 $totalJankCount 次微卡顿（帧耗时超预算 1.5 倍以上）。"
        }

        return parts.joinToString(" ")
    }

    private fun round1(v: Float): Float = (v * 10f).roundToInt() / 10f
    private fun round2(v: Float): Float = (v * 100f).roundToInt() / 100f
}
