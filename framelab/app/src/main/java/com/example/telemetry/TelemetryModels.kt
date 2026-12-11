package com.example.telemetry

enum class ThermalLevel(val labelZh: String, val severity: Int) {
    NONE("正常", 0),
    LIGHT("轻度温升", 1),
    MODERATE("中度发热", 2),
    SEVERE("严重降频", 3),
    CRITICAL("临界高温", 4),
}

enum class OverlayLayoutMode(val labelZh: String, val descZh: String) {
    COMPACT("紧凑胶囊", "单行横条显示 FPS、温度与 CPU，游戏遮挡极小"),
    STANDARD("标准面板", "完整实时仪表盘，含迷你波形图与开始/结束按钮"),
    MINIMAL("极简角标", "仅显示实时帧率数字与录制指示点"),
}

data class OverlayConfig(
    val layoutMode: OverlayLayoutMode = OverlayLayoutMode.STANDARD,
    val opacity: Float = 0.88f,
    val scale: Float = 1.0f,
    val sampleIntervalMs: Long = 1000L,
    val showFps: Boolean = true,
    val showFrameTime: Boolean = true,
    val showTemp: Boolean = true,
    val showCpu: Boolean = true,
    val showGpu: Boolean = true,
    val showRam: Boolean = true,
    val showPower: Boolean = false,
    val showSparkline: Boolean = true,
    val targetFps: Int = 60,
    val lockPosition: Boolean = false,
)

data class DeviceHardwareInfo(
    val deviceModel: String = "",
    val manufacturer: String = "",
    val socName: String = "",
    val cpuCores: Int = 8,
    val cpuMaxFreqMhz: Int = 0,
    val gpuRenderer: String = "检测中...",
    val gpuVendor: String = "",
    val glesVersion: String = "",
    val totalRamMb: Long = 0L,
    val refreshRateHz: Float = 60f,
    val androidVersion: String = "",
)

data class LiveTelemetrySnapshot(
    val timestampMs: Long = System.currentTimeMillis(),
    val fps: Float = 0f,
    val targetRefreshRate: Float = 60f,
    val frameTimeMs: Float = 16.67f,
    val jankCountInInterval: Int = 0,
    val cpuUsagePercent: Float = 0f,
    val cpuFreqMhz: Int = 0,
    val cpuSourceLabel: String = "SysFS",
    val gpuUsagePercent: Float = 0f,
    val gpuFreqMhz: Int = 0,
    val gpuSourceLabel: String = "渲染估算",
    val batteryTempCelsius: Float = 30.0f,
    val cpuTempCelsius: Float = 34.0f,
    val thermalLevel: ThermalLevel = ThermalLevel.NONE,
    val thermalHeadroom: Float? = null,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val ramUsagePercent: Float = 0f,
    val batteryLevelPercent: Int = 100,
    val batteryPowerWatts: Float = 0f,
    val isCharging: Boolean = false,
)

data class TelemetrySamplePoint(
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
