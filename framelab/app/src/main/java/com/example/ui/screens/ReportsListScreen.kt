package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BenchmarkSessionEntity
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
import com.example.ui.theme.VoltMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ReportsListScreen(
    sessions: List<BenchmarkSessionEntity>,
    onOpenReport: (Long) -> Unit,
    onDeleteReport: (Long) -> Unit,
    onGoToDashboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "性能测试报告",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimaryDark,
                        )
                        Text(
                            text = if (sessions.isEmpty()) {
                                "记录每局游戏的帧率稳定性、热降频与硬件负载"
                            } else {
                                "共保存 ${sessions.size} 份本地测试记录"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryDark,
                        )
                    }
                }
            }

            if (sessions.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = CarbonSurfaceElevated,
                        border = BorderStroke(1.dp, CarbonBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = CyanMuted,
                                modifier = Modifier.size(64.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Analytics,
                                        contentDescription = null,
                                        tint = CyanElectric,
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                            }
                            Text(
                                text = "暂无性能测试报告",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimaryDark,
                            )
                            Text(
                                text = "在控制台或悬浮窗点击「开始监控」，游玩后点击「结束」即可自动生成包含帧率曲线、温度走势与瓶颈诊断的完整报告。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondaryDark,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onGoToDashboard,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VoltEmerald,
                                    contentColor = CarbonVoid,
                                ),
                                modifier = Modifier.testTag("empty_reports_go_dashboard_btn"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Text("前往控制台开始测试", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(sessions, key = { it.id }) { session ->
                    ReportSessionCard(
                        session = session,
                        onClick = { onOpenReport(session.id) },
                        onDelete = { onDeleteReport(session.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportSessionCard(
    session: BenchmarkSessionEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val gradeColor = gradeColorFor(session.grade)
    val dateStr = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
        .format(Date(session.endedAtMs))
    val durationSec = (session.durationMs / 1000L).coerceAtLeast(1L)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("report_card_${session.id}"),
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
                        color = gradeColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, gradeColor.copy(alpha = 0.65f)),
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = session.grade,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = gradeColor,
                            )
                        }
                    }

                    Column {
                        Text(
                            text = session.gameName,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$dateStr · 时长 ${durationSec}s · ${session.overallScore}分",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryDark,
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_report_${session.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "删除报告",
                        tint = TextSecondaryDark,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CarbonSurface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ReportMiniStat("平均帧率", "${session.avgFps}", VoltEmerald)
                ReportMiniStat("1% Low", "${session.fps1PercentLow}", CyanElectric)
                ReportMiniStat("峰值温度", "${session.peakBatteryTempC}°C", SolarAmber)
                ReportMiniStat("CPU/GPU", "${session.avgCpuPercent.roundToInt()}/${session.avgGpuPercent.roundToInt()}%", VioletGpu)
            }
        }
    }
}

@Composable
private fun ReportMiniStat(
    label: String,
    value: String,
    color: Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondaryDark,
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = color,
        )
    }
}

fun gradeColorFor(grade: String): Color = when (grade) {
    "S" -> VoltEmerald
    "A" -> CyanElectric
    "B" -> SolarAmber
    "C" -> Color(0xFFFB923C)
    else -> CrimsonPulse
}
