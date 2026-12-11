package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TelemetrySampleEntity
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurfaceElevated
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.VioletGpu
import com.example.ui.theme.VoltEmerald
import kotlin.math.roundToInt

@Composable
fun LiveFpsGauge(
    fps: Float,
    targetFps: Int,
    frameTimeMs: Float,
    isRecording: Boolean,
    modifier: Modifier = Modifier,
) {
    val maxScale = maxOf(targetFps.toFloat(), 60f)
    val targetSweepFraction = (fps / maxScale).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetSweepFraction,
        animationSpec = tween(durationMillis = 320),
        label = "fpsGaugeSweep",
    )

    val arcColor = when {
        fps >= targetFps * 0.88f -> VoltEmerald
        fps >= targetFps * 0.62f -> SolarAmber
        else -> CrimsonPulse
    }

    Box(
        modifier = modifier.size(164.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val strokePx = 12.dp.toPx()
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)

            // Background track arc
            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Active telemetry arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(CyanElectric, arcColor, arcColor),
                ),
                startAngle = 140f,
                sweepAngle = 260f * animatedFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) CrimsonPulse else CyanElectric),
                )
                Text(
                    text = if (isRecording) "REC" else "LIVE",
                    color = if (isRecording) CrimsonPulse else CyanElectric,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                )
            }
            Text(
                text = "${fps.roundToInt()}",
                color = arcColor,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 42.sp,
                lineHeight = 46.sp,
            )
            Text(
                text = "FPS · ${frameTimeMs}ms",
                color = TextSecondaryDark,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
            )
        }
    }
}

data class ChartSeriesSpec(
    val label: String,
    val color: Color,
    val values: List<Float>,
    val unit: String,
)

@Composable
fun ScrubbableTelemetryChart(
    title: String,
    samples: List<TelemetrySampleEntity>,
    seriesList: List<ChartSeriesSpec>,
    yMin: Float,
    yMax: Float,
    referenceLineValue: Float? = null,
    referenceLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    var selectedIndex by remember(samples) { mutableStateOf<Int?>(null) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CarbonSurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, CarbonBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryDark,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    seriesList.forEach { series ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(series.color),
                            )
                            Text(
                                text = series.label,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = TextSecondaryDark,
                            )
                        }
                    }
                }
            }

            if (samples.size < 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "采样点不足（至少需要 2 个采样点生成趋势曲线）",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondaryDark,
                    )
                }
            } else {
                val activeIdx = selectedIndex?.coerceIn(0, samples.lastIndex)
                if (activeIdx != null) {
                    val sample = samples[activeIdx]
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "T+${sample.elapsedMs / 1000L}s",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = CyanElectric,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            seriesList.forEach { series ->
                                val valAtIdx = series.values.getOrNull(activeIdx) ?: 0f
                                Text(
                                    text = "${series.label} ${valAtIdx}${series.unit}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = series.color,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(samples) {
                                detectTapGestures { offset ->
                                    val idx = ((offset.x / size.width.coerceAtLeast(1)) * (samples.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, samples.lastIndex)
                                    selectedIndex = idx
                                }
                            }
                            .pointerInput(samples) {
                                detectHorizontalDragGestures(
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (samples.size - 1))
                                            .roundToInt()
                                            .coerceIn(0, samples.lastIndex)
                                        selectedIndex = idx
                                    },
                                )
                            },
                    ) {
                        val range = (yMax - yMin).coerceAtLeast(1f)
                        val leftPad = 34.dp.toPx()
                        val chartW = (size.width - leftPad - 6.dp.toPx()).coerceAtLeast(10f)
                        val chartH = (size.height - 16.dp.toPx()).coerceAtLeast(10f)
                        val topOffset = 8.dp.toPx()

                        // Horizontal gridlines
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val y = topOffset + chartH * (1f - frac)
                            drawLine(
                                color = Color.White.copy(alpha = 0.07f),
                                start = Offset(leftPad, y),
                                end = Offset(leftPad + chartW, y),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        // Reference target line
                        if (referenceLineValue != null) {
                            val normRef = ((referenceLineValue - yMin) / range).coerceIn(0f, 1f)
                            val refY = topOffset + chartH * (1f - normRef)
                            drawLine(
                                color = VoltEmerald.copy(alpha = 0.45f),
                                start = Offset(leftPad, refY),
                                end = Offset(leftPad + chartW, refY),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                            )
                        }

                        // Plot each series
                        val stepX = chartW / (samples.size - 1).coerceAtLeast(1)
                        seriesList.forEachIndexed { seriesIdx, series ->
                            if (series.values.size < 2) return@forEachIndexed
                            val linePath = Path()
                            val fillPath = Path()

                            series.values.forEachIndexed { idx, value ->
                                val x = leftPad + idx * stepX
                                val norm = ((value - yMin) / range).coerceIn(0f, 1f)
                                val y = topOffset + chartH * (1f - norm)
                                if (idx == 0) {
                                    linePath.moveTo(x, y)
                                    fillPath.moveTo(x, topOffset + chartH)
                                    fillPath.lineTo(x, y)
                                } else {
                                    linePath.lineTo(x, y)
                                    fillPath.lineTo(x, y)
                                }
                            }
                            fillPath.lineTo(leftPad + (series.values.size - 1) * stepX, topOffset + chartH)
                            fillPath.close()

                            if (seriesIdx == 0) {
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            series.color.copy(alpha = 0.24f),
                                            Color.Transparent,
                                        ),
                                    ),
                                )
                            }

                            drawPath(
                                path = linePath,
                                color = series.color,
                                style = Stroke(
                                    width = 2.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                        }

                        // Scrubbing indicator
                        if (activeIdx != null) {
                            val x = leftPad + activeIdx * stepX
                            drawLine(
                                color = Color.White.copy(alpha = 0.45f),
                                start = Offset(x, topOffset),
                                end = Offset(x, topOffset + chartH),
                                strokeWidth = 1.2.dp.toPx(),
                            )
                            seriesList.forEach { series ->
                                val value = series.values.getOrNull(activeIdx) ?: return@forEach
                                val norm = ((value - yMin) / range).coerceIn(0f, 1f)
                                val y = topOffset + chartH * (1f - norm)
                                drawCircle(
                                    color = series.color,
                                    radius = 4.5.dp.toPx(),
                                    center = Offset(x, y),
                                )
                            }
                        }
                    }

                    // Y-axis labels
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${yMax.roundToInt()}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextSecondaryDark,
                        )
                        Text(
                            text = "${((yMin + yMax) / 2f).roundToInt()}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextSecondaryDark,
                        )
                        Text(
                            text = "${yMin.roundToInt()}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextSecondaryDark,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = referenceLabel ?: "拖动曲线可查看逐秒数据",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryDark,
                    )
                    Text(
                        text = "${samples.last().elapsedMs / 1000L}s",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = TextSecondaryDark,
                    )
                }
            }
        }
    }
}

@Composable
fun FpsDistributionCard(
    samples: List<TelemetrySampleEntity>,
    targetFps: Int,
    modifier: Modifier = Modifier,
) {
    if (samples.isEmpty()) return

    val fullCount = samples.count { it.fps >= targetFps * 0.90f }
    val smoothCount = samples.count { it.fps in (targetFps * 0.70f)..<(targetFps * 0.90f) }
    val dropCount = samples.count { it.fps in (targetFps * 0.45f)..<(targetFps * 0.70f) }
    val stutterCount = samples.count { it.fps < targetFps * 0.45f }
    val total = samples.size.toFloat().coerceAtLeast(1f)

    val tiers = listOf(
        Triple("满帧流畅 (≥${(targetFps * 0.9f).roundToInt()})", fullCount / total, VoltEmerald),
        Triple("轻微波动", smoothCount / total, CyanElectric),
        Triple("中度掉帧", dropCount / total, SolarAmber),
        Triple("严重卡顿", stutterCount / total, CrimsonPulse),
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CarbonSurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, CarbonBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "帧率区间分布",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimaryDark,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White.copy(alpha = 0.06f)),
            ) {
                tiers.forEach { (_, ratio, color) ->
                    if (ratio > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(ratio)
                                .height(14.dp)
                                .background(color),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tiers.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { (label, ratio, color) ->
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(color),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondaryDark,
                                        fontSize = 12.sp,
                                    )
                                }
                                Text(
                                    text = "${(ratio * 100f).roundToInt()}%",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = color,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
