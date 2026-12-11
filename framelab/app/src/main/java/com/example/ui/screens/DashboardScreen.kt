package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.telemetry.DeviceHardwareInfo
import com.example.telemetry.LiveTelemetrySnapshot
import com.example.telemetry.OverlayConfig
import com.example.telemetry.ThermalLevel
import com.example.ui.components.LiveFpsGauge
import com.example.ui.components.MiniFpsSparkline
import com.example.ui.components.formatElapsedShort
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceBright
import com.example.ui.theme.CarbonSurfaceElevated
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CrimsonMuted
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarMuted
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.VioletGpu
import com.example.ui.theme.VoltEmerald
import com.example.ui.theme.VoltMuted
import kotlin.math.roundToInt

private val presetGames = listOf("原神", "王者荣耀", "和平精英", "崩坏：星穹铁道", "绝区零", "三角洲行动")
private val targetFpsOptions = listOf(30, 60, 90, 120)

@Composable
fun DashboardScreen(
    hardwareInfo: DeviceHardwareInfo,
    snapshot: LiveTelemetrySnapshot,
    fpsHistory: List<Float>,
    overlayConfig: OverlayConfig,
    hasOverlayPermission: Boolean,
    isOverlayRunning: Boolean,
    isRecording: Boolean,
    isSavingReport: Boolean,
    recordingElapsedMs: Long,
    recordedSampleCount: Int,
    selectedGameName: String,
    onRequestOverlayPermission: () -> Unit,
    onToggleOverlay: (Boolean) -> Unit,
    onToggleRecording: () -> Unit,
    onSelectGameName: (String) -> Unit,
    onSelectTargetFps: (Int) -> Unit,
    onNavigateToOverlaySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCustomGameDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0E1520), CarbonVoid, CarbonVoid),
                ),
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Header with SoC / GPU hardware badge
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FrameLab 控制台",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimaryDark,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${hardwareInfo.socName.ifBlank { "SoC" }} · ${hardwareInfo.gpuRenderer}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CyanMuted.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, CyanElectric.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = "${hardwareInfo.refreshRateHz.roundToInt()}Hz",
                            color = CyanElectric,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // 2. Floating Window Control & Permission Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = CarbonSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (isOverlayRunning) CyanElectric.copy(alpha = 0.6f) else CarbonBorder,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isOverlayRunning) CyanMuted else CarbonSurfaceBright,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Layers,
                                            contentDescription = "游戏悬浮窗",
                                            tint = if (isOverlayRunning) CyanElectric else TextSecondaryDark,
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "游戏性能悬浮窗",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimaryDark,
                                    )
                                    Text(
                                        text = when {
                                            !hasOverlayPermission -> "需开启悬浮窗权限后方可在游戏上层显示"
                                            isOverlayRunning -> "悬浮窗已开启 · 可直接启动游戏查看"
                                            else -> "开启后可在游戏界面实时监控与启停测试"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (!hasOverlayPermission) SolarAmber else TextSecondaryDark,
                                    )
                                }
                            }

                            Switch(
                                checked = isOverlayRunning,
                                onCheckedChange = { checked ->
                                    if (!hasOverlayPermission) {
                                        onRequestOverlayPermission()
                                    } else {
                                        onToggleOverlay(checked)
                                    }
                                },
                                modifier = Modifier.testTag("overlay_toggle_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CarbonVoid,
                                    checkedTrackColor = CyanElectric,
                                    uncheckedTrackColor = CarbonSurfaceBright,
                                ),
                            )
                        }

                        if (!hasOverlayPermission) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onRequestOverlayPermission)
                                    .testTag("grant_overlay_permission_btn"),
                                color = SolarMuted.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.5f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Security,
                                            contentDescription = null,
                                            tint = SolarAmber,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "点击前往系统设置授予「显示在其他应用上层」权限",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = SolarAmber,
                                        )
                                    }
                                    Text(
                                        text = "去授权",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SolarAmber,
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "当前模式：${overlayConfig.layoutMode.labelZh} · 采样 ${overlayConfig.sampleIntervalMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark,
                                )
                                TextButton(
                                    onClick = onNavigateToOverlaySettings,
                                    modifier = Modifier.testTag("configure_overlay_link"),
                                ) {
                                    Text("自定义悬浮窗", color = CyanElectric)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Hero Live Telemetry Cockpit
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = CarbonSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isRecording) CrimsonPulse.copy(alpha = 0.65f) else CarbonBorder,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            LiveFpsGauge(
                                fps = snapshot.fps,
                                targetFps = overlayConfig.targetFps,
                                frameTimeMs = snapshot.frameTimeMs,
                                isRecording = isRecording,
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = selectedGameName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimaryDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                AnimatedVisibility(visible = isRecording) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = CrimsonMuted.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, CrimsonPulse.copy(alpha = 0.5f)),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "已录制 ${formatElapsedShort(recordingElapsedMs)}",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = CrimsonPulse,
                                            )
                                            Text(
                                                text = "$recordedSampleCount 样本",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp,
                                                color = TextPrimaryDark,
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "实时帧率曲线 (目标 ${overlayConfig.targetFps} FPS)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark,
                                )
                                MiniFpsSparkline(
                                    samples = fpsHistory,
                                    targetFps = overlayConfig.targetFps,
                                    lineColor = if (snapshot.fps >= overlayConfig.targetFps * 0.88f) VoltEmerald else SolarAmber,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.03f))
                                        .padding(6.dp),
                                )
                            }
                        }

                        // Primary Start / Stop Action Button
                        Button(
                            onClick = onToggleRecording,
                            enabled = !isSavingReport,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("dashboard_record_toggle_btn"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecording) CrimsonPulse else VoltEmerald,
                                contentColor = CarbonVoid,
                            ),
                        ) {
                            if (isSavingReport) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = CarbonVoid,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "正在生成性能测试报告...",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            } else {
                                Icon(
                                    imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isRecording) "结束监控并生成测试报告" else "开始持续性能监控",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // 4. Real-time Hardware Metrics Grid (Temp, CPU, GPU, RAM, Power, Frame Budget)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "实时硬件遥测",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryDark,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val tempColor = when {
                            snapshot.batteryTempCelsius >= 43f || snapshot.thermalLevel.severity >= 3 -> CrimsonPulse
                            snapshot.batteryTempCelsius >= 39f || snapshot.thermalLevel.severity >= 1 -> SolarAmber
                            else -> CyanElectric
                        }
                        TelemetryMetricTile(
                            icon = Icons.Rounded.Thermostat,
                            title = "设备温度",
                            primaryValue = "${snapshot.batteryTempCelsius}°C",
                            subValue = "SoC ${snapshot.cpuTempCelsius}°C · ${snapshot.thermalLevel.labelZh}",
                            accentColor = tempColor,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryMetricTile(
                            icon = Icons.Rounded.Memory,
                            title = "CPU 负载",
                            primaryValue = "${snapshot.cpuUsagePercent.roundToInt()}%",
                            subValue = if (snapshot.cpuFreqMhz > 0) {
                                "${snapshot.cpuFreqMhz} MHz · ${hardwareInfo.cpuCores}核"
                            } else {
                                "${hardwareInfo.cpuCores} 核心 · ${snapshot.cpuSourceLabel}"
                            },
                            accentColor = CyanElectric,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TelemetryMetricTile(
                            icon = Icons.Rounded.DeveloperBoard,
                            title = "GPU 负载",
                            primaryValue = "${snapshot.gpuUsagePercent.roundToInt()}%",
                            subValue = if (snapshot.gpuFreqMhz > 0) {
                                "${snapshot.gpuFreqMhz} MHz · ${snapshot.gpuSourceLabel}"
                            } else {
                                snapshot.gpuSourceLabel
                            },
                            accentColor = VioletGpu,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryMetricTile(
                            icon = Icons.Rounded.Speed,
                            title = "内存占用",
                            primaryValue = "${snapshot.ramUsagePercent.roundToInt()}%",
                            subValue = "${snapshot.ramUsedMb} / ${snapshot.ramTotalMb} MB",
                            accentColor = VoltEmerald,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TelemetryMetricTile(
                            icon = Icons.Rounded.Bolt,
                            title = "电池与功耗",
                            primaryValue = if (snapshot.batteryPowerWatts > 0f) {
                                "${snapshot.batteryPowerWatts} W"
                            } else {
                                "${snapshot.batteryLevelPercent}%"
                            },
                            subValue = if (snapshot.isCharging) {
                                "电量 ${snapshot.batteryLevelPercent}% · 充电中"
                            } else {
                                "电量 ${snapshot.batteryLevelPercent}% · 放电中"
                            },
                            accentColor = SolarAmber,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryMetricTile(
                            icon = Icons.Rounded.VideogameAsset,
                            title = "帧耗时预算",
                            primaryValue = "${snapshot.frameTimeMs} ms",
                            subValue = "卡顿 ${snapshot.jankCountInInterval} 次/周期",
                            accentColor = if (snapshot.jankCountInInterval > 0) CrimsonPulse else TextPrimaryDark,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 5. Game Tag & Target FPS Config Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "测试游戏标签",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryDark,
                            )
                            TextButton(
                                onClick = { showCustomGameDialog = true },
                                modifier = Modifier.testTag("custom_game_name_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("自定义名称")
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            presetGames.forEach { game ->
                                FilterChip(
                                    selected = selectedGameName == game,
                                    onClick = { onSelectGameName(game) },
                                    label = { Text(game) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyanMuted,
                                        selectedLabelColor = CyanElectric,
                                    ),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "目标满帧基准",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryDark,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                targetFpsOptions.forEach { fps ->
                                    val selected = overlayConfig.targetFps == fps
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onSelectTargetFps(fps) },
                                        color = if (selected) VoltMuted else CarbonSurfaceBright,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) VoltEmerald else CarbonBorder,
                                        ),
                                    ) {
                                        Text(
                                            text = "${fps}FPS",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = if (selected) VoltEmerald else TextSecondaryDark,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomGameDialog) {
        var text by remember(selectedGameName) { mutableStateOf(selectedGameName) }
        AlertDialog(
            onDismissRequest = { showCustomGameDialog = false },
            title = { Text("自定义测试游戏名称") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("游戏或场景名称") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_game_name_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSelectGameName(text)
                        showCustomGameDialog = false
                    },
                ) {
                    Text("确定", color = CyanElectric)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomGameDialog = false }) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun TelemetryMetricTile(
    icon: ImageVector,
    title: String,
    primaryValue: String,
    subValue: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurfaceElevated,
        border = BorderStroke(1.dp, CarbonBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryDark,
                )
            }
            Text(
                text = primaryValue,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = accentColor,
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
