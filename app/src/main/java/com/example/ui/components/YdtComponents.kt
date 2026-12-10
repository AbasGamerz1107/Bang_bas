package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.UsbOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ftdi.FtdiConnectionState
import com.example.protocol.GraphSamplePoint
import com.example.protocol.SensorChannel
import com.example.protocol.YamahaBikeModel
import com.example.ui.theme.LocalYdtColors
import com.example.ui.theme.MonoTelemetryStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun YdtTopToolbar(
    selectedModel: YamahaBikeModel,
    connectionState: FtdiConnectionState,
    isBenchDemo: Boolean,
    baudRate: Int,
    txPulse: Boolean,
    rxPulse: Boolean,
    isDarkTheme: Boolean,
    activeDtcCount: Int,
    onOpenModelSelector: () -> Unit,
    onOpenUsbConnect: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val ydtColors = LocalYdtColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ydtColors.yamahaHeaderBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Yamaha YDT Branding + Model Selector
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.White,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = "YDT",
                        style = MonoTelemetryStyle.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ydtColors.yamahaHeaderBg
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenModelSelector)
                        .testTag("model_selector_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TwoWheeler,
                            contentDescription = "Select Yamaha Model",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = selectedModel.name,
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedModel.ecuCode} • ${baudRate} bps",
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Right: TX/RX LEDs + USB Status Pill + Theme Toggle
            Row(verticalAlignment = Alignment.CenterVertically) {
                TxRxLedPill(txPulse = txPulse, rxPulse = rxPulse)
                Spacer(modifier = Modifier.width(6.dp))

                val isConnectedOrBench =
                    connectionState == FtdiConnectionState.CONNECTED || isBenchDemo
                val statusColor = when {
                    isBenchDemo -> ydtColors.warnAmber
                    connectionState == FtdiConnectionState.CONNECTED -> ydtColors.okGreen
                    connectionState == FtdiConnectionState.CONNECTING -> ydtColors.txCyan
                    else -> Color.White.copy(alpha = 0.16f)
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenUsbConnect)
                        .testTag("usb_status_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isConnectedOrBench) Icons.Filled.Usb else Icons.Filled.UsbOff,
                            contentDescription = "FTDI USB Connection",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                isBenchDemo -> "BENCH"
                                connectionState == FtdiConnectionState.CONNECTED -> "FTDI"
                                connectionState == FtdiConnectionState.CONNECTING -> "INIT"
                                else -> "USB"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = "Toggle Light or Dark Workshop Mode",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Explicit Bench Simulator Warning Banner (never misleads user about physical FTDI)
        if (isBenchDemo) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ydtColors.warnAmber)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = Color(0xFF1E1B0A),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "BENCH SIMULATOR ACTIVE (No FTDI cable connected)",
                        color = Color(0xFF1E1B0A),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (activeDtcCount > 0) {
                    Text(
                        text = "$activeDtcCount DTC",
                        color = Color(0xFF7F1D1D),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
fun TxRxLedPill(txPulse: Boolean, rxPulse: Boolean) {
    val ydtColors = LocalYdtColors.current
    val txColor by animateColorAsState(
        targetValue = if (txPulse) ydtColors.txCyan else Color.White.copy(alpha = 0.25f),
        label = "tx_led"
    )
    val rxColor by animateColorAsState(
        targetValue = if (rxPulse) ydtColors.rxGreen else Color.White.copy(alpha = 0.25f),
        label = "rx_led"
    )

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.Black.copy(alpha = 0.28f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(txColor)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("TX", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(rxColor)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("RX", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun MultiChannelOscilloscope(
    samples: List<GraphSamplePoint>,
    channels: List<SensorChannel>,
    modifier: Modifier = Modifier
) {
    val ydtColors = LocalYdtColors.current
    val selectedChannels = remember(channels) {
        channels.filter { it.isSelectedForGraph }.take(4)
    }
    var inspectedIndex by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ydtColors.scopeBg)
            .border(1.dp, ydtColors.scopeBorder, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        // Channel Legend Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "YDT OSCILLOSCOPE (${selectedChannels.size}/4 CH)",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF94A3B8)
            )
            if (samples.isNotEmpty()) {
                val displaySample = inspectedIndex?.let { idx ->
                    samples.getOrNull(idx.coerceIn(0, samples.lastIndex))
                } ?: samples.last()
                Text(
                    text = if (inspectedIndex != null) "HOLD CURSOR" else "LIVE STREAM",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (inspectedIndex != null) ydtColors.warnAmber else ydtColors.rxGreen
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Active Channel Pills with live or cursor value
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val activeSample = inspectedIndex?.let { idx ->
                samples.getOrNull(idx.coerceIn(0, samples.lastIndex))
            } ?: samples.lastOrNull()

            selectedChannels.forEach { ch ->
                val valFloat = activeSample?.values?.get(ch.id) ?: ch.currentValue
                val textVal = valFloat?.let {
                    if (ch.id == "rpm" || ch.id == "iap" || ch.id == "isc_step") {
                        "${it.roundToInt()}${ch.unit}"
                    } else {
                        "${"%.1f".format(it)}${ch.unit}"
                    }
                } ?: "--"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xFF1E293B), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(ch.colorHex))
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${ch.shortName}: $textVal",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Waveform Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF050A14))
                .pointerInput(samples.size) {
                    detectTapGestures(
                        onTap = { offset ->
                            if (samples.size > 1) {
                                val ratio = (offset.x / size.width).coerceIn(0f, 1f)
                                val idx = (ratio * (samples.size - 1)).roundToInt()
                                inspectedIndex = if (inspectedIndex == idx) null else idx
                            }
                        },
                        onDoubleTap = { inspectedIndex = null }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val gridDash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

                // Horizontal & Vertical oscilloscope divisions
                for (row in 1..4) {
                    val y = h * (row / 5f)
                    drawLine(
                        color = ydtColors.scopeGrid,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = gridDash
                    )
                }
                for (col in 1..7) {
                    val x = w * (col / 8f)
                    drawLine(
                        color = ydtColors.scopeGrid,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = gridDash
                    )
                }

                if (samples.size >= 2 && selectedChannels.isNotEmpty()) {
                    val count = samples.size
                    val stepX = w / (count - 1).coerceAtLeast(1)

                    selectedChannels.forEach { ch ->
                        val minV = when (ch.id) {
                            "rpm" -> 0f
                            "tps_deg" -> 0f
                            "iap" -> 0f
                            "ect", "iat" -> 0f
                            "batt_v" -> 9f
                            "o2_v" -> 0f
                            else -> ch.specMin
                        }
                        val maxV = when (ch.id) {
                            "rpm" -> 14000f
                            "tps_deg" -> 110f
                            "iap" -> 110f
                            "ect" -> 125f
                            "iat" -> 80f
                            "batt_v" -> 16f
                            "o2_v" -> 1.1f
                            else -> ch.specMax.coerceAtLeast(minV + 1f)
                        }
                        val span = (maxV - minV).coerceAtLeast(0.1f)
                        val path = Path()
                        var started = false

                        samples.forEachIndexed { idx, pt ->
                            val raw = pt.values[ch.id]
                            if (raw != null) {
                                val x = idx * stepX
                                val norm = ((raw - minV) / span).coerceIn(0f, 1f)
                                val y = h - (norm * (h - 12.dp.toPx()) + 6.dp.toPx())
                                if (!started) {
                                    path.moveTo(x, y)
                                    started = true
                                } else {
                                    path.lineTo(x, y)
                                }
                            }
                        }

                        drawPath(
                            path = path,
                            color = Color(ch.colorHex),
                            style = Stroke(
                                width = 2.2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    inspectedIndex?.let { idx ->
                        val cx = idx.coerceIn(0, count - 1) * stepX
                        drawLine(
                            color = Color.White.copy(alpha = 0.7f),
                            start = Offset(cx, 0f),
                            end = Offset(cx, h),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                }
            }

            if (samples.size < 2) {
                Text(
                    text = "Waiting for ECU telemetry stream…\nSelect up to 4 parameters below to plot.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
fun YamahaTachometerGauge(
    rpm: Float?,
    maxGaugeRpm: Int,
    redlineRpm: Int,
    tpsDeg: Float?,
    ectC: Float?,
    battV: Float?,
    modifier: Modifier = Modifier
) {
    val ydtColors = LocalYdtColors.current
    val targetRpm = (rpm ?: 0f).coerceIn(0f, maxGaugeRpm.toFloat())
    val animatedRpm by animateFloatAsState(
        targetValue = targetRpm,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "rpm_needle"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ydtColors.scopeBg,
        border = BorderStroke(1.dp, ydtColors.scopeBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 14.dp.toPx()
                    val pad = strokeW / 2f + 8.dp.toPx()
                    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                    val topLeft = Offset(pad, pad)
                    val startAngle = 135f
                    val sweepTotal = 270f

                    // Track background arc
                    drawArc(
                        color = Color(0xFF1E293B),
                        startAngle = startAngle,
                        sweepAngle = sweepTotal,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    // Redline zone arc
                    val redRatio = (redlineRpm.toFloat() / maxGaugeRpm.toFloat()).coerceIn(0.6f, 0.95f)
                    val redStart = startAngle + sweepTotal * redRatio
                    val redSweep = sweepTotal * (1f - redRatio)
                    drawArc(
                        color = Color(0xFFEF4444).copy(alpha = 0.45f),
                        startAngle = redStart,
                        sweepAngle = redSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                    )

                    // Active RPM arc
                    val activeRatio = (animatedRpm / maxGaugeRpm.toFloat()).coerceIn(0f, 1f)
                    val activeColor = if (animatedRpm >= redlineRpm) Color(0xFFEF4444) else Color(0xFF00D4FF)
                    drawArc(
                        color = activeColor,
                        startAngle = startAngle,
                        sweepAngle = sweepTotal * activeRatio,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    // Needle
                    val needleAngleDeg = startAngle + sweepTotal * activeRatio
                    val needleAngleRad = needleAngleDeg * (PI / 180.0)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = (size.minDimension / 2f) - pad - 8.dp.toPx()
                    val tip = Offset(
                        x = center.x + (radius * cos(needleAngleRad)).toFloat(),
                        y = center.y + (radius * sin(needleAngleRad)).toFloat()
                    )
                    drawLine(
                        color = Color(0xFFF97316),
                        start = center,
                        end = tip,
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 7.dp.toPx(),
                        center = center
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 64.dp)
                ) {
                    Text(
                        text = rpm?.roundToInt()?.toString() ?: "----",
                        style = MonoTelemetryStyle.copy(fontSize = 30.sp, color = Color.White)
                    )
                    Text(
                        text = "RPM",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                GaugeStatChip(
                    label = "TPS",
                    value = tpsDeg?.let { "${"%.1f".format(it)}°" } ?: "--",
                    color = Color(0xFF22C55E)
                )
                GaugeStatChip(
                    label = "COOLANT",
                    value = ectC?.let { "${"%.1f".format(it)}°C" } ?: "--",
                    color = if ((ectC ?: 0f) > 105f) Color(0xFFEF4444) else Color(0xFFF59E0B)
                )
                GaugeStatChip(
                    label = "BATTERY",
                    value = battV?.let { "${"%.1f".format(it)}V" } ?: "--",
                    color = Color(0xFF38BDF8)
                )
            }
        }
    }
}

@Composable
private fun GaugeStatChip(label: String, value: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF1E293B)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
            Text(
                text = value,
                style = MonoTelemetryStyle.copy(fontSize = 15.sp, color = color)
            )
        }
    }
}

@Composable
fun RecordingIndicatorPill(isRecording: Boolean, sampleCount: Int, onToggleRecord: () -> Unit) {
    val ydtColors = LocalYdtColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isRecording) ydtColors.faultRed else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggleRecord)
            .testTag("record_toggle_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.FiberManualRecord,
                contentDescription = null,
                tint = if (isRecording) Color.White else ydtColors.faultRed,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (isRecording) "REC ($sampleCount)" else "Record",
                style = MaterialTheme.typography.labelLarge,
                color = if (isRecording) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
