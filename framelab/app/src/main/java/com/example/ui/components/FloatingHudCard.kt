package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.telemetry.LiveTelemetrySnapshot
import com.example.telemetry.OverlayConfig
import com.example.telemetry.OverlayLayoutMode
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.ui.theme.VioletGpu
import com.example.ui.theme.VoltEmerald
import kotlin.math.roundToInt

/**
 * Shared floating HUD composable rendered both inside WindowManager overlay and
 * inside the in-app Overlay Settings live preview.
 */
@Composable
fun FloatingHudCard(
    snapshot: LiveTelemetrySnapshot,
    fpsHistory: List<Float>,
    config: OverlayConfig,
    isRecording: Boolean,
    elapsedMs: Long,
    gameName: String,
    onToggleRecording: () -> Unit,
    onCycleMode: () -> Unit,
    onOpenApp: (() -> Unit)? = null,
    onCloseOverlay: (() -> Unit)? = null,
    onDragDelta: ((dx: Float, dy: Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val dragModifier = if (onDragDelta != null && !config.lockPosition) {
        Modifier.pointerInput(config.lockPosition) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                onDragDelta(dragAmount.x, dragAmount.y)
            }
        }
    } else {
        Modifier
    }

    val containerColor = CarbonSurface.copy(alpha = config.opacity.coerceIn(0.35f, 0.98f))
    val borderColor = if (isRecording) CrimsonPulse.copy(alpha = 0.7f) else CarbonBorder

    val fpsColor = when {
        snapshot.fps >= config.targetFps * 0.88f -> VoltEmerald
        snapshot.fps >= config.targetFps * 0.62f -> SolarAmber
        else -> CrimsonPulse
    }

    val tempColor = when {
        snapshot.batteryTempCelsius >= 43f -> CrimsonPulse
        snapshot.batteryTempCelsius >= 39f -> SolarAmber
        else -> CyanElectric
    }

    when (config.layoutMode) {
        OverlayLayoutMode.MINIMAL -> {
            Surface(
                modifier = modifier.then(dragModifier),
                shape = RoundedCornerShape(50),
                color = containerColor,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) CrimsonPulse else CyanElectric),
                    )
                    Text(
                        text = "${snapshot.fps.roundToInt()} FPS",
                        color = fpsColor,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (13 * config.scale).sp,
                    )
                    if (config.showTemp) {
                        Text(
                            text = "${snapshot.batteryTempCelsius}°C",
                            color = tempColor,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = (11 * config.scale).sp,
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleRecording)
                            .testTag("overlay_minimal_record_btn"),
                        color = if (isRecording) CrimsonPulse.copy(alpha = 0.22f) else VoltEmerald.copy(alpha = 0.22f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = if (isRecording) "结束监控" else "开始监控",
                                tint = if (isRecording) CrimsonPulse else VoltEmerald,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onCycleMode),
                        color = Color.White.copy(alpha = 0.08f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = "切换样式",
                                tint = TextSecondaryDark,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }

        OverlayLayoutMode.COMPACT -> {
            Surface(
                modifier = modifier.then(dragModifier),
                shape = RoundedCornerShape(14.dp),
                color = containerColor,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (config.showFps) {
                        CompactMetricItem(
                            label = "FPS",
                            value = "${snapshot.fps.roundToInt()}",
                            valueColor = fpsColor,
                            scale = config.scale,
                        )
                    }
                    if (config.showTemp) {
                        CompactMetricItem(
                            label = "TEMP",
                            value = "${snapshot.batteryTempCelsius}°",
                            valueColor = tempColor,
                            scale = config.scale,
                        )
                    }
                    if (config.showCpu) {
                        CompactMetricItem(
                            label = "CPU",
                            value = "${snapshot.cpuUsagePercent.roundToInt()}%",
                            valueColor = CyanElectric,
                            scale = config.scale,
                        )
                    }
                    if (config.showGpu) {
                        CompactMetricItem(
                            label = "GPU",
                            value = "${snapshot.gpuUsagePercent.roundToInt()}%",
                            valueColor = VioletGpu,
                            scale = config.scale,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onToggleRecording)
                                .testTag("overlay_compact_record_btn"),
                            color = if (isRecording) CrimsonPulse.copy(alpha = 0.25f) else VoltEmerald.copy(alpha = 0.22f),
                            border = BorderStroke(
                                1.dp,
                                if (isRecording) CrimsonPulse else VoltEmerald,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isRecording) "结束测试" else "开始测试",
                                    tint = if (isRecording) CrimsonPulse else VoltEmerald,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (isRecording) formatElapsedShort(elapsedMs) else "开始",
                                    color = if (isRecording) CrimsonPulse else VoltEmerald,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = "切换悬浮窗模式",
                            tint = TextSecondaryDark,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onCycleMode)
                                .padding(3.dp),
                        )

                        if (onCloseOverlay != null) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "关闭悬浮窗",
                                tint = TextSecondaryDark,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onCloseOverlay)
                                    .padding(3.dp),
                            )
                        }
                    }
                }
            }
        }

        OverlayLayoutMode.STANDARD -> {
            val cardWidth = (244f * config.scale).dp
            Surface(
                modifier = modifier
                    .width(cardWidth)
                    .then(dragModifier),
                shape = RoundedCornerShape(16.dp),
                color = containerColor,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = 10.dp,
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isRecording) CrimsonPulse else CyanElectric),
                            )
                            Text(
                                text = gameName,
                                color = TextPrimaryDark,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isRecording) {
                                Text(
                                    text = formatElapsedShort(elapsedMs),
                                    color = CrimsonPulse,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (onOpenApp != null) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = "回到主界面",
                                    tint = TextSecondaryDark,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onOpenApp)
                                        .padding(3.dp),
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = "切换模式",
                                tint = TextSecondaryDark,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onCycleMode)
                                    .padding(3.dp),
                            )
                            if (onCloseOverlay != null) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "关闭悬浮窗",
                                    tint = TextSecondaryDark,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onCloseOverlay)
                                        .padding(3.dp),
                                )
                            }
                        }
                    }

                    // FPS & Mini Sparkline row
                    if (config.showFps || config.showSparkline) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            if (config.showFps) {
                                Column {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = "${snapshot.fps.roundToInt()}",
                                            color = fpsColor,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (24 * config.scale).sp,
                                            lineHeight = (26 * config.scale).sp,
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "FPS",
                                            color = TextSecondaryDark,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(bottom = 3.dp),
                                        )
                                    }
                                    if (config.showFrameTime) {
                                        Text(
                                            text = "${snapshot.frameTimeMs} ms",
                                            color = TextSecondaryDark,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                            }

                            if (config.showSparkline) {
                                MiniFpsSparkline(
                                    samples = fpsHistory,
                                    targetFps = config.targetFps,
                                    lineColor = fpsColor,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 10.dp)
                                        .height(34.dp),
                                )
                            }
                        }
                    }

                    // Hardware Telemetry Chips
                    val chips = buildList {
                        if (config.showTemp) {
                            add(Triple("TEMP", "${snapshot.batteryTempCelsius}°C", tempColor))
                        }
                        if (config.showCpu) {
                            val freqText = if (snapshot.cpuFreqMhz > 0) " ${snapshot.cpuFreqMhz}M" else ""
                            add(Triple("CPU", "${snapshot.cpuUsagePercent.roundToInt()}%$freqText", CyanElectric))
                        }
                        if (config.showGpu) {
                            add(Triple("GPU", "${snapshot.gpuUsagePercent.roundToInt()}%", VioletGpu))
                        }
                        if (config.showRam) {
                            add(Triple("RAM", "${snapshot.ramUsagePercent.roundToInt()}%", TextPrimaryDark))
                        }
                        if (config.showPower) {
                            add(Triple("PWR", "${snapshot.batteryPowerWatts}W", SolarAmber))
                        }
                    }

                    if (chips.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            chips.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    pair.forEach { (label, value, color) ->
                                        HudStatBox(
                                            label = label,
                                            value = value,
                                            valueColor = color,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Start / Stop Action Button
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleRecording)
                            .testTag("overlay_standard_record_btn"),
                        color = if (isRecording) CrimsonPulse.copy(alpha = 0.22f) else VoltEmerald.copy(alpha = 0.18f),
                        border = BorderStroke(
                            1.dp,
                            if (isRecording) CrimsonPulse else VoltEmerald,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 7.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = if (isRecording) CrimsonPulse else VoltEmerald,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isRecording) "结束并生成报告" else "开始持续监控",
                                color = if (isRecording) CrimsonPulse else VoltEmerald,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMetricItem(
    label: String,
    value: String,
    valueColor: Color,
    scale: Float,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = TextSecondaryDark,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (13 * scale).sp,
        )
    }
}

@Composable
private fun HudStatBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = TextSecondaryDark,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
        )
        Text(
            text = value,
            color = valueColor,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            maxLines = 1,
        )
    }
}

@Composable
fun MiniFpsSparkline(
    samples: List<Float>,
    targetFps: Int,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val maxVal = maxOf(targetFps.toFloat(), samples.maxOrNull() ?: 60f, 60f)
        val targetY = size.height * (1f - (targetFps.toFloat() / maxVal).coerceIn(0f, 1f))
        drawLine(
            color = Color.White.copy(alpha = 0.14f),
            start = Offset(0f, targetY),
            end = Offset(size.width, targetY),
            strokeWidth = 1.dp.toPx(),
        )

        if (samples.size < 2) return@Canvas

        val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
        val linePath = Path()
        val fillPath = Path()

        samples.forEachIndexed { index, fps ->
            val x = index * stepX
            val normalized = (fps / maxVal).coerceIn(0f, 1f)
            val y = size.height * (1f - normalized)
            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo((samples.size - 1) * stepX, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent),
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

fun formatElapsedShort(elapsedMs: Long): String {
    val totalSec = (elapsedMs / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}
