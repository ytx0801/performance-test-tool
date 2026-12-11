package com.example.ui

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.FrameLabApp
import com.example.data.BenchmarkSessionEntity
import com.example.data.TelemetrySampleEntity
import com.example.telemetry.DeviceHardwareInfo
import com.example.telemetry.LiveTelemetrySnapshot
import com.example.telemetry.OverlayConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = (application as FrameLabApp).sessionManager
    private val benchmarkRepo = sessionManager.benchmarkRepository

    val hardwareInfo: StateFlow<DeviceHardwareInfo> = sessionManager.hardwareInfo
    val liveSnapshot: StateFlow<LiveTelemetrySnapshot> = sessionManager.liveSnapshot
    val recentFpsHistory: StateFlow<List<Float>> = sessionManager.recentFpsHistory
    val isRecording: StateFlow<Boolean> = sessionManager.isRecording
    val isOverlayRunning: StateFlow<Boolean> = sessionManager.isOverlayRunning
    val recordingElapsedMs: StateFlow<Long> = sessionManager.recordingElapsedMs
    val recordedSampleCount: StateFlow<Int> = sessionManager.recordedSampleCount
    val selectedGameName: StateFlow<String> = sessionManager.selectedGameName
    val overlayConfig: StateFlow<OverlayConfig> = sessionManager.overlayConfig
    val latestCompletedReportId: StateFlow<Long?> = sessionManager.latestCompletedReportId
    val isSavingReport: StateFlow<Boolean> = sessionManager.isSavingReport

    val allSessions: StateFlow<List<BenchmarkSessionEntity>> = benchmarkRepo.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    private val _hasOverlayPermission = MutableStateFlow(Settings.canDrawOverlays(application))
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    init {
        sessionManager.acquireTelemetryLoop()
    }

    override fun onCleared() {
        sessionManager.releaseTelemetryLoop()
        super.onCleared()
    }

    fun refreshOverlayPermission() {
        _hasOverlayPermission.value = Settings.canDrawOverlays(getApplication())
    }

    fun toggleOverlay(enable: Boolean) {
        refreshOverlayPermission()
        if (enable) {
            if (_hasOverlayPermission.value) {
                sessionManager.startOverlayService()
            }
        } else {
            sessionManager.stopOverlayService()
        }
    }

    fun toggleRecording() {
        if (isRecording.value) {
            sessionManager.stopRecordingAndGenerateReport()
        } else {
            sessionManager.startRecording()
        }
    }

    fun consumeCompletedReportId() {
        sessionManager.consumeLatestCompletedReportId()
    }

    fun selectGameName(name: String) {
        sessionManager.updateGameName(name)
    }

    fun updateOverlayConfig(transform: (OverlayConfig) -> OverlayConfig) {
        sessionManager.updateOverlayConfig(transform)
    }

    fun cycleOverlayMode() {
        sessionManager.cycleOverlayMode()
    }

    fun getSessionFlow(reportId: Long): Flow<BenchmarkSessionEntity?> =
        benchmarkRepo.getSession(reportId)

    fun getSamplesFlow(reportId: Long): Flow<List<TelemetrySampleEntity>> =
        benchmarkRepo.getSamples(reportId)

    fun deleteReport(reportId: Long) {
        viewModelScope.launch {
            benchmarkRepo.deleteSession(reportId)
        }
    }

    fun buildShareReportText(session: BenchmarkSessionEntity): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            .format(Date(session.endedAtMs))
        val durationSec = session.durationMs / 1000L
        return buildString {
            appendLine("【FrameLab 游戏性能测试报告】")
            appendLine("测试项目：${session.gameName}（目标 ${session.targetFps} FPS）")
            appendLine("综合评级：${session.grade} 级 · ${session.overallScore} 分")
            appendLine("测试时间：$dateStr（持续 ${durationSec} 秒，采样 ${session.sampleCount} 次）")
            appendLine("设备平台：${session.deviceModel} | ${session.socName} | ${session.gpuRenderer}")
            appendLine()
            appendLine("核心性能指标：")
            appendLine("- 平均帧率：${session.avgFps} FPS（最低 ${session.minFps} / 最高 ${session.maxFps}）")
            appendLine("- 1% Low 帧率：${session.fps1PercentLow} FPS | 稳帧率：${session.fpsStabilityPercent}%")
            appendLine("- 平均帧耗时：${session.avgFrameTimeMs} ms | 微卡顿：${session.totalJankCount} 次")
            appendLine("- 温度表现：电池均值 ${session.avgBatteryTempC}°C / 峰值 ${session.peakBatteryTempC}°C（温升 ${session.tempRiseC}°C）")
            appendLine("- CPU 负载：均值 ${session.avgCpuPercent}% / 峰值 ${session.peakCpuPercent}%")
            appendLine("- GPU 负载：均值 ${session.avgGpuPercent}% / 峰值 ${session.peakGpuPercent}%")
            appendLine("- 内存与功耗：峰值内存 ${session.peakRamMb} MB | 均值功耗 ${session.avgPowerWatts} W")
            appendLine()
            appendLine("智能诊断：${session.diagnosisSummary}")
        }
    }
}
