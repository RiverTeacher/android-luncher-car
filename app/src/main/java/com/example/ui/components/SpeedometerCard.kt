package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.telemetry.GpsStatus
import com.example.data.telemetry.TelemetryState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val MAX_GAUGE_SPEED_KMH = 160f

@Composable
fun SpeedometerCard(
    telemetry: TelemetryState,
    onResetMaxSpeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedSpeed by animateFloatAsState(
        targetValue = telemetry.speedKmh.coerceIn(0f, MAX_GAUGE_SPEED_KMH),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "speed_arc"
    )
    val animatedAccelG by animateFloatAsState(
        targetValue = telemetry.accelerationG.coerceIn(-0.6f, 0.6f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "accel_g"
    )

    val speedColor = when {
        animatedSpeed >= 100f -> MaterialTheme.colorScheme.error
        animatedSpeed >= 65f -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val cyanColor = MaterialTheme.colorScheme.primary
    val emeraldColor = MaterialTheme.colorScheme.tertiary
    val amberColor = MaterialTheme.colorScheme.secondary
    val coralColor = MaterialTheme.colorScheme.error

    CockpitPanel(
        modifier = modifier.testTag("speedometer_card"),
        accentGlow = speedColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top telemetry strip: GPS status + Max Speed reset chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val (dotColor, label) = when (telemetry.gpsStatus) {
                        GpsStatus.LOCKED -> emeraldColor to stringResource(R.string.speed_gps_locked)
                        GpsStatus.SEARCHING -> amberColor to stringResource(R.string.speed_gps_searching)
                        GpsStatus.PERMISSION_REQUIRED -> coralColor to stringResource(R.string.speed_gps_denied)
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f))
                        .clickable(onClick = onResetMaxSpeed)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("reset_max_speed_chip")
                ) {
                    Text(
                        text = "${stringResource(R.string.speed_max_label)} ${telemetry.maxSpeedKmh.roundToInt()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Center radial arc gauge & large digital km/h display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val diameter = min(size.width, size.height) * 0.92f
                    val radius = diameter / 2f
                    val center = Offset(size.width / 2f, size.height / 2f + diameter * 0.06f)
                    val topLeft = Offset(center.x - radius, center.y - radius)
                    val arcSize = Size(diameter, diameter)
                    val strokeWidth = (diameter * 0.075f).coerceIn(10f, 22f)

                    val startAngle = 150f
                    val totalSweep = 240f
                    val fraction = (animatedSpeed / MAX_GAUGE_SPEED_KMH).coerceIn(0f, 1f)
                    val activeSweep = totalSweep * fraction

                    // Background arc track
                    drawArc(
                        color = trackColor,
                        startAngle = startAngle,
                        sweepAngle = totalSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    // Perimeter scale ticks (0..160 every 20 km/h)
                    val tickCount = 8
                    for (i in 0..tickCount) {
                        val deg = startAngle + (totalSweep / tickCount) * i
                        val rad = deg * (PI / 180.0)
                        val innerR = radius - strokeWidth * 1.15f
                        val outerR = radius - strokeWidth * 0.65f
                        val p1 = Offset(
                            x = center.x + (innerR * cos(rad)).toFloat(),
                            y = center.y + (innerR * sin(rad)).toFloat()
                        )
                        val p2 = Offset(
                            x = center.x + (outerR * cos(rad)).toFloat(),
                            y = center.y + (outerR * sin(rad)).toFloat()
                        )
                        drawLine(
                            color = tickColor,
                            start = p1,
                            end = p2,
                            strokeWidth = if (i % 2 == 0) 3f else 2f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Active speed sweep arc with automotive spectrum gradient
                    if (activeSweep > 1f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to cyanColor,
                                0.45f to emeraldColor,
                                0.72f to amberColor,
                                1.0f to coralColor,
                                center = center
                            ),
                            startAngle = startAngle,
                            sweepAngle = activeSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        // Glowing indicator bead at tip of active arc
                        val tipRad = (startAngle + activeSweep) * (PI / 180.0)
                        val tipOffset = Offset(
                            x = center.x + (radius * cos(tipRad)).toFloat(),
                            y = center.y + (radius * sin(tipRad)).toFloat()
                        )
                        drawCircle(
                            color = speedColor.copy(alpha = 0.35f),
                            radius = strokeWidth * 0.95f,
                            center = tipOffset
                        )
                        drawCircle(
                            color = Color.White,
                            radius = strokeWidth * 0.35f,
                            center = tipOffset
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Text(
                        text = telemetry.speedKmh.roundToInt().toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 62.sp,
                            lineHeight = 62.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("speed_value_text")
                    )
                    Text(
                        text = stringResource(R.string.speed_unit_kmh),
                        style = MaterialTheme.typography.labelLarge,
                        color = speedColor
                    )
                }
            }

            // Bottom Accelerometer G-Force bar (brake left / accel right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.speed_accel_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                ) {
                    val barHeight = size.height
                    val centerX = size.width / 2f

                    // Track
                    drawRoundRect(
                        color = trackColor,
                        cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                    )

                    // Center tick
                    drawLine(
                        color = Color.White.copy(alpha = 0.45f),
                        start = Offset(centerX, 0f),
                        end = Offset(centerX, barHeight),
                        strokeWidth = 2f
                    )

                    // Active G deflection
                    val normalized = (animatedAccelG / 0.6f).coerceIn(-1f, 1f)
                    val fillWidth = (size.width / 2f) * kotlin.math.abs(normalized)
                    if (fillWidth > 2f) {
                        val isAccel = normalized >= 0f
                        drawRoundRect(
                            color = if (isAccel) cyanColor else amberColor,
                            topLeft = Offset(
                                x = if (isAccel) centerX else centerX - fillWidth,
                                y = 0f
                            ),
                            size = Size(fillWidth, barHeight),
                            cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                        )
                    }
                }

                Text(
                    text = String.format("%+.2fG", telemetry.accelerationG),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(44.dp)
                )
            }
        }
    }
}
