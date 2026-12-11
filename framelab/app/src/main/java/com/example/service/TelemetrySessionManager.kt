package com.example.service

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.example.data.BenchmarkRepository
import com.example.data.FrameLabDatabase
import com.example.data.OverlayPreferencesRepository
import com.example.telemetry.DeviceHardwareInfo
import com.example.telemetry.FpsTracker
import com.example.telemetry.HardwareTelemetryReader
import com.example.telemetry.LiveTelemetrySnapshot
import com.example.telemetry.OverlayConfig
import com.example.telemetry.OverlayLayoutMode
import com.example.telemetry.TelemetrySamplePoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Collections

/**
 * Application-scoped telemetry & benchmark coordinator shared between MainActivity UI
 * and FloatingMonitorService overlay.
 */
class TelemetrySessionManager(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database = FrameLabDatabase.getInstance(appContext)
    val benchmarkRepository = BenchmarkRepository(database.benchmarkDao())
    val preferencesRepository = OverlayPreferencesRepository(appContext)

    private val telemetryReader = HardwareTelemetryReader(appContext)
    private val fpsTracker = FpsTracker()

    val overlayConfig: StateFlow<OverlayConfig> = preferencesRepository.overlayConfigFlow
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = OverlayConfig(),
        )

    val selectedGameName: StateFlow<String> = preferencesRepository.selectedGameNameFlow
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = "原神",
        )

    private val _hardwareInfo = MutableStateFlow(DeviceHardwareInfo())
    val hardwareInfo: StateFlow<DeviceHardwareInfo> = _hardwareInfo.asStateFlow()

    private val _liveSnapshot = MutableStateFlow(LiveTelemetrySnapshot())
    val liveSnapshot: StateFlow<LiveTelemetrySnapshot> = _liveSnapshot.asStateFlow()

    private val _recentFpsHistory = MutableStateFlow<List<Float>>(emptyList())
    val recentFpsHistory: StateFlow<List<Float>> = _recentFpsHistory.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isOverlayRunning = MutableStateFlow(false)
    val isOverlayRunning: StateFlow<Boolean> = _isOverlayRunning.asStateFlow()

    private val _recordingElapsedMs = MutableStateFlow(0L)
    val recordingElapsedMs: StateFlow<Long> = _recordingElapsedMs.asStateFlow()

    private val _recordedSampleCount = MutableStateFlow(0)
    val recordedSampleCount: StateFlow<Int> = _recordedSampleCount.asStateFlow()

    private val _latestCompletedReportId = MutableStateFlow<Long?>(null)
    val latestCompletedReportId: StateFlow<Long?> = _latestCompletedReportId.asStateFlow()

    private val _isSavingReport = MutableStateFlow(false)
    val isSavingReport: StateFlow<Boolean> = _isSavingReport.asStateFlow()

    private val recordedSamples = Collections.synchronizedList(mutableListOf<TelemetrySamplePoint>())
    private var recordingStartedAtMs: Long = 0L
    private var samplingJob: Job? = null
    private var activeConsumers = 0

    init {
        scope.launch {
            val info = telemetryReader.readDeviceHardwareInfo()
            _hardwareInfo.value = info
            fpsTracker.updateRefreshRate(info.refreshRateHz)
        }
    }

    @Synchronized
    fun acquireTelemetryLoop() {
        activeConsumers++
        ensureSamplingLoopRunning()
    }

    @Synchronized
    fun releaseTelemetryLoop() {
        activeConsumers = (activeConsumers - 1).coerceAtLeast(0)
        if (activeConsumers == 0 && !_isRecording.value && !_isOverlayRunning.value) {
            samplingJob?.cancel()
            samplingJob = null
            fpsTracker.stop()
        }
    }

    fun hasOverlayPermission(): Boolean {
        return Settings.canDrawOverlays(appContext)
    }

    fun setOverlayRunningState(running: Boolean) {
        _isOverlayRunning.value = running
        if (running) {
            ensureSamplingLoopRunning()
        } else if (activeConsumers == 0 && !_isRecording.value) {
            samplingJob?.cancel()
            samplingJob = null
            fpsTracker.stop()
        }
    }

    fun startOverlayService() {
        if (!hasOverlayPermission()) return
        val intent = Intent(appContext, FloatingMonitorService::class.java).apply {
            action = FloatingMonitorService.ACTION_SHOW_OVERLAY
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.startForegroundService(intent)
        } else {
            appContext.startService(intent)
        }
    }

    fun stopOverlayService() {
        val intent = Intent(appContext, FloatingMonitorService::class.java).apply {
            action = FloatingMonitorService.ACTION_HIDE_OVERLAY
        }
        appContext.startService(intent)
        _isOverlayRunning.value = false
    }

    fun startRecording() {
        if (_isRecording.value || _isSavingReport.value) return
        recordedSamples.clear()
        recordingStartedAtMs = System.currentTimeMillis()
        _recordingElapsedMs.value = 0L
        _recordedSampleCount.value = 0
        _isRecording.value = true
        ensureSamplingLoopRunning()
    }

    fun stopRecordingAndGenerateReport(onReportReady: ((Long) -> Unit)? = null) {
        if (!_isRecording.value || _isSavingReport.value) return
        _isRecording.value = false
        _isSavingReport.value = true

        val endedAtMs = System.currentTimeMillis()
        val startedAtMs = recordingStartedAtMs
        val samplesSnapshot = synchronized(recordedSamples) { recordedSamples.toList() }
        val gameName = selectedGameName.value
        val config = overlayConfig.value
        val hwInfo = _hardwareInfo.value

        scope.launch(Dispatchers.IO) {
            val reportId = benchmarkRepository.saveCompletedSession(
                gameName = gameName,
                startedAtMs = startedAtMs,
                endedAtMs = endedAtMs,
                targetFps = config.targetFps,
                sampleIntervalMs = config.sampleIntervalMs,
                hardwareInfo = hwInfo,
                samples = samplesSnapshot,
            )
            _isSavingReport.value = false
            _recordingElapsedMs.value = 0L
            _recordedSampleCount.value = 0
            _latestCompletedReportId.value = reportId
            onReportReady?.invoke(reportId)
        }
    }

    fun consumeLatestCompletedReportId() {
        _latestCompletedReportId.value = null
    }

    fun updateGameName(name: String) {
        scope.launch {
            preferencesRepository.setSelectedGameName(name)
        }
    }

    fun updateOverlayConfig(transform: (OverlayConfig) -> OverlayConfig) {
        scope.launch {
            preferencesRepository.updateConfig(transform)
        }
    }

    fun cycleOverlayMode() {
        updateOverlayConfig { current ->
            val next = when (current.layoutMode) {
                OverlayLayoutMode.STANDARD -> OverlayLayoutMode.COMPACT
                OverlayLayoutMode.COMPACT -> OverlayLayoutMode.MINIMAL
                OverlayLayoutMode.MINIMAL -> OverlayLayoutMode.STANDARD
            }
            current.copy(layoutMode = next)
        }
    }

    @Synchronized
    private fun ensureSamplingLoopRunning() {
        if (samplingJob?.isActive == true) return
        fpsTracker.start()
        samplingJob = scope.launch {
            while (isActive) {
                val intervalMs = overlayConfig.value.sampleIntervalMs.coerceIn(500L, 2000L)
                val (fps, frameTimeMs, janks) = fpsTracker.pollFpsAndResetJank()
                val snapshot = telemetryReader.sampleSnapshot(
                    fps = fps,
                    frameTimeMs = frameTimeMs,
                    jankCount = janks,
                )
                _liveSnapshot.value = snapshot

                val updatedHistory = (_recentFpsHistory.value + snapshot.fps).takeLast(32)
                _recentFpsHistory.value = updatedHistory

                if (_isRecording.value) {
                    val elapsed = (System.currentTimeMillis() - recordingStartedAtMs).coerceAtLeast(0L)
                    _recordingElapsedMs.value = elapsed
                    recordedSamples.add(
                        TelemetrySamplePoint(
                            elapsedMs = elapsed,
                            fps = snapshot.fps,
                            frameTimeMs = snapshot.frameTimeMs,
                            cpuUsagePercent = snapshot.cpuUsagePercent,
                            cpuFreqMhz = snapshot.cpuFreqMhz,
                            gpuUsagePercent = snapshot.gpuUsagePercent,
                            batteryTempCelsius = snapshot.batteryTempCelsius,
                            cpuTempCelsius = snapshot.cpuTempCelsius,
                            ramUsedMb = snapshot.ramUsedMb,
                            ramUsagePercent = snapshot.ramUsagePercent,
                            powerWatts = snapshot.batteryPowerWatts,
                            jankCount = snapshot.jankCountInInterval,
                        )
                    )
                    _recordedSampleCount.value = recordedSamples.size
                }

                delay(intervalMs)
            }
        }
    }
}
