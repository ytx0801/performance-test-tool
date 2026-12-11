package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BenchmarkSessionEntity
import com.example.data.TelemetrySampleEntity
import com.example.ui.components.ChartSeriesSpec
import com.example.ui.components.FpsDistributionCard
import com.example.ui.components.ScrubbableTelemetryChart
import com.example.ui.components.formatElapsedShort
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceElevated
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.VioletGpu
import com.example.ui.theme.VoltEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailScreen(
    session: BenchmarkSessionEntity?,
    samples: List<TelemetrySampleEntity>,
    onBack: () -> Unit,
    onDelete: (Long) -> Unit,
    buildShareText: (BenchmarkSessionEntity) -> String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CarbonVoid,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = session?.gameName ?: "性能测试报告",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("report_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                        )
                    }
                },
                actions = {
                    if (session != null) {
                        IconButton(
                            onClick = {
                                val text = buildShareText(session)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "FrameLab 性能测试报告 - ${session.gameName}")
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "分享性能测试报告"))
                            },
                            modifier = Modifier.testTag("report_share_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "分享报告",
                                tint = CyanElectric,
                            )
                        }
                        IconButton(
                            onClick = {
                                onDelete(session.id)
                                onBack()
                            },
                            modifier = Modifier.testTag("report_delete_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "删除报告",
                                tint = TextSecondaryDark,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CarbonVoid,
                    titleContentColor = TextPrimaryDark,
                    navigationIconContentColor = TextPrimaryDark,
                ),
            )
        },
    ) { innerPadding ->
        if (session == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text("正在加载测试报告...", color = TextSecondaryDark)
            }
            return@Scaffold
        }

        val gradeColor = gradeColorFor(session.grade)
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            .format(Date(session.endedAtMs))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. Hero Score & Device Metadata
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = CarbonSurfaceElevated,
                        border = BorderStroke(1.dp, gradeColor.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = gradeColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.5.dp, gradeColor),
                                modifier = Modifier.size(76.dp),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = session.grade,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 34.sp,
                                        color = gradeColor,
                                        lineHeight = 36.sp,
                                    )
                                    Text(
                                        text = "${session.overallScore}分",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = gradeColor,
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${session.gameName} · 性能综合报告",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimaryDark,
                                )
                                Text(
                                    text = "时长 ${formatElapsedShort(session.durationMs)} · 采样 ${session.sampleCount} 次 · 目标 ${session.targetFps} FPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanElectric,
                                )
                                Text(
                                    text = "${session.deviceModel} (${session.socName}) · ${session.gpuRenderer}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondaryDark,
                                )
                                Text(
                                    text = dateStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryDark,
                                )
                            }
                        }
                    }
                }

                // 2. Automated Bottleneck & Thermal Diagnosis
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = CyanMuted.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, CyanElectric.copy(alpha = 0.4f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = CyanElectric,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "测试结论与瓶颈诊断",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CyanElectric,
                                )
                            }
                            Text(
                                text = session.diagnosisSummary,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimaryDark,
                            )
                        }
                    }
                }

                // 3. Key Telemetry Summary Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SummaryStatCell("平均帧率", "${session.avgFps} FPS", "最低 ${session.minFps} / 最高 ${session.maxFps}", VoltEmerald, Modifier.weight(1f))
                            SummaryStatCell("1% Low 帧率", "${session.fps1PercentLow} FPS", "稳帧率 ${session.fpsStabilityPercent}%", CyanElectric, Modifier.weight(1f))
                            SummaryStatCell("平均帧耗时", "${session.avgFrameTimeMs} ms", "微卡顿 ${session.totalJankCount} 次", if (session.totalJankCount > 5) CrimsonPulse else TextPrimaryDark, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SummaryStatCell("峰值温度", "${session.peakBatteryTempC}°C", "温升 ${session.tempRiseC}°C · SoC ${session.peakCpuTempC}°C", SolarAmber, Modifier.weight(1f))
                            SummaryStatCell("CPU 均值/峰值", "${session.avgCpuPercent}%", "峰值 ${session.peakCpuPercent}%", CyanElectric, Modifier.weight(1f))
                            SummaryStatCell("GPU 均值/峰值", "${session.avgGpuPercent}%", "峰值 ${session.peakGpuPercent}%", VioletGpu, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SummaryStatCell("峰值内存占用", "${session.peakRamMb} MB", "均值 ${session.avgRamPercent}%", VoltEmerald, Modifier.weight(1f))
                            SummaryStatCell("平均整机功耗", "${session.avgPowerWatts} W", "峰值 ${session.peakPowerWatts} W", SolarAmber, Modifier.weight(1f))
                        }
                    }
                }

                // 4. FPS Distribution Bar
                item {
                    FpsDistributionCard(
                        samples = samples,
                        targetFps = session.targetFps,
                    )
                }

                // 5. FPS Trend Chart (Interactive Scrubbing)
                item {
                    val maxFpsChart = maxOf(session.targetFps.toFloat() + 10f, session.maxFps + 5f, 65f)
                    ScrubbableTelemetryChart(
                        title = "FPS 帧率趋势图",
                        samples = samples,
                        seriesList = listOf(
                            ChartSeriesSpec(
                                label = "FPS",
                                color = VoltEmerald,
                                values = samples.map { it.fps },
                                unit = "",
                            ),
                        ),
                        yMin = 0f,
                        yMax = maxFpsChart,
                        referenceLineValue = session.targetFps.toFloat(),
                        referenceLabel = "虚线为目标 ${session.targetFps} FPS · 可左右拖动查看逐秒帧率",
                    )
                }

                // 6. Temperature Curve Chart
                item {
                    val minTemp = (samples.minOfOrNull { it.batteryTempCelsius } ?: 25f) - 3f
                    val maxTemp = maxOf(
                        samples.maxOfOrNull { it.cpuTempCelsius } ?: 48f,
                        samples.maxOfOrNull { it.batteryTempCelsius } ?: 42f,
                    ) + 4f
                    ScrubbableTelemetryChart(
                        title = "温度变化趋势 (°C)",
                        samples = samples,
                        seriesList = listOf(
                            ChartSeriesSpec(
                                label = "电池",
                                color = SolarAmber,
                                values = samples.map { it.batteryTempCelsius },
                                unit = "°C",
                            ),
                            ChartSeriesSpec(
                                label = "SoC",
                                color = CrimsonPulse,
                                values = samples.map { it.cpuTempCelsius },
                                unit = "°C",
                            ),
                        ),
                        yMin = minTemp.coerceAtLeast(15f),
                        yMax = maxTemp.coerceAtLeast(45f),
                    )
                }

                // 7. CPU & GPU Utilization Chart
                item {
                    ScrubbableTelemetryChart(
                        title = "CPU 与 GPU 负载曲线 (%)",
                        samples = samples,
                        seriesList = listOf(
                            ChartSeriesSpec(
                                label = "CPU",
                                color = CyanElectric,
                                values = samples.map { it.cpuUsagePercent },
                                unit = "%",
                            ),
                            ChartSeriesSpec(
                                label = "GPU",
                                color = VioletGpu,
                                values = samples.map { it.gpuUsagePercent },
                                unit = "%",
                            ),
                        ),
                        yMin = 0f,
                        yMax = 100f,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCell(
    label: String,
    primary: String,
    secondary: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CarbonBorder),
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryDark,
            )
            Text(
                text = primary,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = accentColor,
            )
            Text(
                text = secondary,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryDark,
                fontSize = 10.sp,
            )
        }
    }
}
