package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import kotlin.math.abs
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
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // Automatically switch to sleek horizontal digital speedometer when height is tight (e.g. phone landscape)
            val useHorizontalBarGauge = maxHeight < 165.dp

            if (useHorizontalBarGauge) {
                HorizontalDigitalSpeedometer(
                    telemetry = telemetry,
                    animatedSpeed = animatedSpeed,
                    animatedAccelG = animatedAccelG,
                    speedColor = speedColor,
                    trackColor = trackColor,
                    cyanColor = cyanColor,
                    emeraldColor = emeraldColor,
                    amberColor = amberColor,
                    coralColor = coralColor,
                    onResetMaxSpeed = onResetMaxSpeed
                )
            } else {
                RadialArcSpeedometer(
                    telemetry = telemetry,
                    animatedSpeed = animatedSpeed,
                    animatedAccelG = animatedAccelG,
                    speedColor = speedColor,
                    trackColor = trackColor,
                    tickColor = tickColor,
                    cyanColor = cyanColor,
                    emeraldColor = emeraldColor,
                    amberColor = amberColor,
                    coralColor = coralColor,
                    onResetMaxSpeed = onResetMaxSpeed
                )
            }
        }
    }
}

@Composable
private fun HorizontalDigitalSpeedometer(
    telemetry: TelemetryState,
    animatedSpeed: Float,
    animatedAccelG: Float,
    speedColor: Color,
    trackColor: Color,
    cyanColor: Color,
    emeraldColor: Color,
    amberColor: Color,
    coralColor: Color,
    onResetMaxSpeed: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left: Oversized legible digital speed readout + km/h unit
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = telemetry.speedKmh.roundToInt().toString(),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 48.sp,
                    lineHeight = 48.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.testTag("speed_value_text")
            )
            Text(
                text = stringResource(R.string.speed_unit_kmh),
                style = MaterialTheme.typography.labelLarge,
                color = speedColor,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        // Right: GPS status + max speed, horizontal speed bar, and compact G-force indicator
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GpsStatusChip(
                    gpsStatus = telemetry.gpsStatus,
                    emeraldColor = emeraldColor,
                    amberColor = amberColor,
                    coralColor = coralColor
                )
                MaxSpeedChip(
                    maxSpeedKmh = telemetry.maxSpeedKmh,
                    onResetMaxSpeed = onResetMaxSpeed
                )
            }

            // Horizontal spectrum speed bar (0..160 km/h)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            ) {
                val h = size.height
                val radius = CornerRadius(h / 2f, h / 2f)
                drawRoundRect(
                    color = trackColor,
                    cornerRadius = radius
                )
                val fraction = (animatedSpeed / MAX_GAUGE_SPEED_KMH).coerceIn(0f, 1f)
                val fillW = size.width * fraction
                if (fillW > 2f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            0.0f to cyanColor,
                            0.45f to emeraldColor,
                            0.72f to amberColor,
                            1.0f to coralColor
                        ),
                        size = Size(fillW, h),
                        cornerRadius = radius
                    )
                    drawCircle(
                        color = Color.White,
                        radius = h * 0.36f,
                        center = Offset(fillW - h * 0.3f, h / 2f)
                    )
                }
            }

            AccelGForceBar(
                accelerationG = telemetry.accelerationG,
                animatedAccelG = animatedAccelG,
                trackColor = trackColor,
                cyanColor = cyanColor,
                amberColor = amberColor
            )
        }
    }
}

@Composable
private fun RadialArcSpeedometer(
    telemetry: TelemetryState,
    animatedSpeed: Float,
    animatedAccelG: Float,
    speedColor: Color,
    trackColor: Color,
    tickColor: Color,
    cyanColor: Color,
    emeraldColor: Color,
    amberColor: Color,
    coralColor: Color,
    onResetMaxSpeed: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GpsStatusChip(
                gpsStatus = telemetry.gpsStatus,
                emeraldColor = emeraldColor,
                amberColor = amberColor,
                coralColor = coralColor
            )
            MaxSpeedChip(
                maxSpeedKmh = telemetry.maxSpeedKmh,
                onResetMaxSpeed = onResetMaxSpeed
            )
        }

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

                drawArc(
                    color = trackColor,
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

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
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Text(
                    text = telemetry.speedKmh.roundToInt().toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 58.sp,
                        lineHeight = 58.sp,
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

        AccelGForceBar(
            accelerationG = telemetry.accelerationG,
            animatedAccelG = animatedAccelG,
            trackColor = trackColor,
            cyanColor = cyanColor,
            amberColor = amberColor
        )
    }
}

@Composable
private fun GpsStatusChip(
    gpsStatus: GpsStatus,
    emeraldColor: Color,
    amberColor: Color,
    coralColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val (dotColor, label) = when (gpsStatus) {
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
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MaxSpeedChip(
    maxSpeedKmh: Float,
    onResetMaxSpeed: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f))
            .clickable(onClick = onResetMaxSpeed)
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .testTag("reset_max_speed_chip")
    ) {
        Text(
            text = "${stringResource(R.string.speed_max_label)} ${maxSpeedKmh.roundToInt()}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AccelGForceBar(
    accelerationG: Float,
    animatedAccelG: Float,
    trackColor: Color,
    cyanColor: Color,
    amberColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.speed_accel_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
        ) {
            val barHeight = size.height
            val centerX = size.width / 2f

            drawRoundRect(
                color = trackColor,
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
            )

            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(centerX, 0f),
                end = Offset(centerX, barHeight),
                strokeWidth = 2f
            )

            val normalized = (animatedAccelG / 0.6f).coerceIn(-1f, 1f)
            val fillWidth = (size.width / 2f) * abs(normalized)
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
            text = String.format("%+.2fG", accelerationG),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(42.dp)
        )
    }
}
