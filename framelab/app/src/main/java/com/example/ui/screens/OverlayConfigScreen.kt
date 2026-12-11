package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.telemetry.LiveTelemetrySnapshot
import com.example.telemetry.OverlayConfig
import com.example.telemetry.OverlayLayoutMode
import com.example.ui.components.FloatingHudCard
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceBright
import com.example.ui.theme.CarbonSurfaceElevated
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.VoltEmerald
import com.example.ui.theme.VoltMuted
import kotlin.math.roundToInt

@Composable
fun OverlayConfigScreen(
    snapshot: LiveTelemetrySnapshot,
    fpsHistory: List<Float>,
    config: OverlayConfig,
    hasOverlayPermission: Boolean,
    isOverlayRunning: Boolean,
    isRecording: Boolean,
    elapsedMs: Long,
    gameName: String,
    onRequestOverlayPermission: () -> Unit,
    onToggleOverlay: (Boolean) -> Unit,
    onToggleRecording: () -> Unit,
    onCycleMode: () -> Unit,
    onUpdateConfig: ((OverlayConfig) -> OverlayConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            },
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasNotificationPermission = granted },
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CarbonVoid),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "悬浮窗设置与实时预览",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimaryDark,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "自定义游戏内悬浮 HUD 样式、采样精度与显示指标，所有修改即时同步到屏幕悬浮窗。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryDark,
                    )
                }
            }

            // 1. Live Interactive HUD Preview Stage
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF070B10),
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(226.dp),
                    ) {
                        // Subtle blueprint grid background simulating game scene
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val step = 24.dp.toPx()
                            var x = 0f
                            while (x < size.width) {
                                drawLine(
                                    color = Color.White.copy(alpha = 0.04f),
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = 1f,
                                )
                                x += step
                            }
                            var y = 0f
                            while (y < size.height) {
                                drawLine(
                                    color = Color.White.copy(alpha = 0.04f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f,
                                )
                                y += step
                            }
                        }

                        Text(
                            text = "LIVE PREVIEW · 可直接交互",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextSecondaryDark.copy(alpha = 0.7f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(12.dp),
                        ) {
                            FloatingHudCard(
                                snapshot = snapshot,
                                fpsHistory = fpsHistory,
                                config = config,
                                isRecording = isRecording,
                                elapsedMs = elapsedMs,
                                gameName = gameName,
                                onToggleRecording = onToggleRecording,
                                onCycleMode = onCycleMode,
                            )
                        }
                    }
                }
            }

            // 2. Launch / Stop Overlay CTA + Permissions
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = CarbonSurfaceElevated,
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = {
                                if (!hasOverlayPermission) {
                                    onRequestOverlayPermission()
                                } else {
                                    onToggleOverlay(!isOverlayRunning)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("overlay_launch_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isOverlayRunning) Color(0xFF334155) else CyanElectric,
                                contentColor = if (isOverlayRunning) TextPrimaryDark else CarbonVoid,
                            ),
                        ) {
                            Text(
                                text = when {
                                    !hasOverlayPermission -> "授权并开启游戏悬浮窗"
                                    isOverlayRunning -> "关闭系统悬浮窗"
                                    else -> "立即开启系统悬浮窗"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        PermissionStatusRow(
                            title = "悬浮窗权限 (SYSTEM_ALERT_WINDOW)",
                            granted = hasOverlayPermission,
                            onGrantClick = onRequestOverlayPermission,
                        )

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            PermissionStatusRow(
                                title = "前台服务通知权限",
                                granted = hasNotificationPermission,
                                onGrantClick = {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                            )
                        }
                    }
                }
            }

            // 3. Layout Mode Selector
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = CarbonSurfaceElevated,
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "悬浮窗样式",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimaryDark,
                        )
                        OverlayLayoutMode.entries.forEach { mode ->
                            val selected = config.layoutMode == mode
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onUpdateConfig { it.copy(layoutMode = mode) }
                                    }
                                    .testTag("overlay_mode_${mode.name.lowercase()}"),
                                color = if (selected) CyanMuted.copy(alpha = 0.6f) else CarbonSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) CyanElectric else CarbonBorder,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.labelZh,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) CyanElectric else TextPrimaryDark,
                                        )
                                        Text(
                                            text = mode.descZh,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondaryDark,
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "已选中",
                                            tint = CyanElectric,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Opacity, Scale, Sampling Interval
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = CarbonSurfaceElevated,
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "外观与采样频率",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimaryDark,
                        )

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("背景透明度", style = MaterialTheme.typography.bodyMedium, color = TextSecondaryDark)
                                Text(
                                    text = "${(config.opacity * 100).roundToInt()}%",
                                    fontFamily = JetBrainsMonoFamily,
                                    color = CyanElectric,
                                )
                            }
                            Slider(
                                value = config.opacity,
                                onValueChange = { v -> onUpdateConfig { it.copy(opacity = v) } },
                                valueRange = 0.40f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CyanElectric,
                                    activeTrackColor = CyanElectric,
                                ),
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("悬浮窗缩放比例", style = MaterialTheme.typography.bodyMedium, color = TextSecondaryDark)
                                Text(
                                    text = "${((config.scale * 100).roundToInt() / 100f)}x",
                                    fontFamily = JetBrainsMonoFamily,
                                    color = CyanElectric,
                                )
                            }
                            Slider(
                                value = config.scale,
                                onValueChange = { v -> onUpdateConfig { it.copy(scale = v) } },
                                valueRange = 0.85f..1.20f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CyanElectric,
                                    activeTrackColor = CyanElectric,
                                ),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("遥测采样频率", style = MaterialTheme.typography.bodyMedium, color = TextSecondaryDark)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    500L to "500ms 高频",
                                    1000L to "1000ms 标准",
                                    2000L to "2000ms 省电",
                                ).forEach { (interval, label) ->
                                    val selected = config.sampleIntervalMs == interval
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                onUpdateConfig { it.copy(sampleIntervalMs = interval) }
                                            },
                                        color = if (selected) VoltMuted else CarbonSurface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) VoltEmerald else CarbonBorder,
                                        ),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = label,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp,
                                                color = if (selected) VoltEmerald else TextSecondaryDark,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        MetricToggleRow(
                            title = "锁定悬浮窗位置（防止游戏中误拖拽）",
                            checked = config.lockPosition,
                            onCheckedChange = { locked ->
                                onUpdateConfig { it.copy(lockPosition = locked) }
                            },
                        )
                    }
                }
            }

            // 5. Telemetry Metrics Toggles
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = CarbonSurfaceElevated,
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "悬浮窗展示指标",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimaryDark,
                        )
                        MetricToggleRow("帧率 (FPS)", config.showFps) { v ->
                            onUpdateConfig { it.copy(showFps = v) }
                        }
                        MetricToggleRow("单帧耗时 (ms)", config.showFrameTime) { v ->
                            onUpdateConfig { it.copy(showFrameTime = v) }
                        }
                        MetricToggleRow("迷你帧率波形图", config.showSparkline) { v ->
                            onUpdateConfig { it.copy(showSparkline = v) }
                        }
                        MetricToggleRow("电池/SoC 温度 (°C)", config.showTemp) { v ->
                            onUpdateConfig { it.copy(showTemp = v) }
                        }
                        MetricToggleRow("CPU 使用率与频率", config.showCpu) { v ->
                            onUpdateConfig { it.copy(showCpu = v) }
                        }
                        MetricToggleRow("GPU 负载 (%)", config.showGpu) { v ->
                            onUpdateConfig { it.copy(showGpu = v) }
                        }
                        MetricToggleRow("系统内存占用 (RAM)", config.showRam) { v ->
                            onUpdateConfig { it.copy(showRam = v) }
                        }
                        MetricToggleRow("实时功耗 (Watts)", config.showPower) { v ->
                            onUpdateConfig { it.copy(showPower = v) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    granted: Boolean,
    onGrantClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (granted) VoltEmerald else SolarAmber,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimaryDark,
            )
        }
        if (granted) {
            Text(
                text = "已授权",
                style = MaterialTheme.typography.labelMedium,
                color = VoltEmerald,
            )
        } else {
            TextButton(onClick = onGrantClick) {
                Text("去开启", color = SolarAmber)
            }
        }
    }
}

@Composable
private fun MetricToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimaryDark,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CarbonVoid,
                checkedTrackColor = CyanElectric,
                uncheckedTrackColor = CarbonSurfaceBright,
            ),
        )
    }
}
