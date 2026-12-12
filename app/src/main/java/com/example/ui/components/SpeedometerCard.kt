package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SilverSecondary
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
        animatedSpeed >= 100f -> CoralAlert
        animatedSpeed >= 65f -> AmberSignal
        else -> EmeraldAccent
    }

    val trackColor = Color.White.copy(alpha = 0.12f)
    val tickColor = Color.White.copy(alpha = 0.24f)

    CockpitPanel(
        modifier = modifier.testTag("speedometer_card"),
        accentGlow = speedColor
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // Seamlessly adapt between compact horizontal bar gauge and tall radial arc gauge
            val useHorizontalBarGauge = maxHeight < 165.dp

            if (useHorizontalBarGauge) {
                HorizontalDigitalSpeedometer(
                    telemetry = telemetry,
                    animatedSpeed = animatedSpeed,
                    animatedAccelG = animatedAccelG,
                    speedColor = speedColor,
                    trackColor = trackColor,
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
    onResetMaxSpeed: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left: Crisp pure-white tabular speed readout
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = telemetry.speedKmh.roundToInt().toString(),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 46.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = PureWhite,
                maxLines = 1,
                modifier = Modifier.testTag("speed_value_text")
            )
            Text(
                text = stringResource(R.string.speed_unit_kmh),
                style = MaterialTheme.typography.labelLarge,
                color = speedColor,
                modifier = Modifier.padding(bottom = 5.dp)
            )
        }

        // Right: Telemetry pills, cyan-to-emerald horizontal precision speed bar, and G-force bar
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GpsStatusPill(gpsStatus = telemetry.gpsStatus)
                MaxSpeedGlassChip(
                    maxSpeedKmh = telemetry.maxSpeedKmh,
                    onResetMaxSpeed = onResetMaxSpeed
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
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
                            0.0f to CyanAccent,
                            0.55f to EmeraldAccent,
                            0.80f to AmberSignal,
                            1.0f to CoralAlert
                        ),
                        size = Size(fillW, h),
                        cornerRadius = radius
                    )
                    drawCircle(
                        color = PureWhite,
                        radius = h * 0.42f,
                        center = Offset(fillW - h * 0.25f, h / 2f)
                    )
                }
            }

            AccelGForceBar(
                accelerationG = telemetry.accelerationG,
                animatedAccelG = animatedAccelG,
                trackColor = trackColor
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
            GpsStatusPill(gpsStatus = telemetry.gpsStatus)
            MaxSpeedGlassChip(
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
                val diameter = min(size.width, size.height) * 0.90f
                val radius = diameter / 2f
                val center = Offset(size.width / 2f, size.height / 2f + diameter * 0.06f)
                val topLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(diameter, diameter)
                val strokeWidth = (diameter * 0.068f).coerceIn(9f, 18f)

                val startAngle = 150f
                val totalSweep = 240f
                val fraction = (animatedSpeed / MAX_GAUGE_SPEED_KMH).coerceIn(0f, 1f)
                val activeSweep = totalSweep * fraction

                // Frosted background arc track
                drawArc(
                    color = trackColor,
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Fine precision instrument ticks (every 10 km/h)
                val tickCount = 16
                for (i in 0..tickCount) {
                    val deg = startAngle + (totalSweep / tickCount) * i
                    val rad = deg * (PI / 180.0)
                    val isMajor = i % 2 == 0
                    val innerR = radius - strokeWidth * (if (isMajor) 1.30f else 1.05f)
                    val outerR = radius - strokeWidth * 0.72f
                    val p1 = Offset(
                        x = center.x + (innerR * cos(rad)).toFloat(),
                        y = center.y + (innerR * sin(rad)).toFloat()
                    )
                    val p2 = Offset(
                        x = center.x + (outerR * cos(rad)).toFloat(),
                        y = center.y + (outerR * sin(rad)).toFloat()
                    )
                    drawLine(
                        color = if (isMajor) tickColor else tickColor.copy(alpha = 0.5f),
                        start = p1,
                        end = p2,
                        strokeWidth = if (isMajor) 2.5f else 1.5f,
                        cap = StrokeCap.Round
                    )
                }

                if (activeSweep > 1f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to CyanAccent,
                            0.48f to EmeraldAccent,
                            0.74f to AmberSignal,
                            1.0f to CoralAlert,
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
                        color = PureWhite,
                        radius = strokeWidth * 0.38f,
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
                        fontSize = 56.sp,
                        lineHeight = 56.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = PureWhite,
                    modifier = Modifier.testTag("speed_value_text")
                )
                Text(
                    text = stringResource(R.string.speed_unit_kmh).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = speedColor
                )
            }
        }

        AccelGForceBar(
            accelerationG = telemetry.accelerationG,
            animatedAccelG = animatedAccelG,
            trackColor = trackColor
        )
    }
}

@Composable
private fun GpsStatusPill(gpsStatus: GpsStatus) {
    val (dotColor, label) = when (gpsStatus) {
        GpsStatus.LOCKED -> EmeraldAccent to stringResource(R.string.speed_gps_locked)
        GpsStatus.SEARCHING -> AmberSignal to stringResource(R.string.speed_gps_searching)
        GpsStatus.PERMISSION_REQUIRED -> CoralAlert to stringResource(R.string.speed_gps_denied)
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.75.dp, GlassBorderMid, RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SilverSecondary
        )
    }
}

@Composable
private fun MaxSpeedGlassChip(
    maxSpeedKmh: Float,
    onResetMaxSpeed: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.75.dp, GlassBorderMid, RoundedCornerShape(999.dp))
            .clickable(onClick = onResetMaxSpeed)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("reset_max_speed_chip")
    ) {
        Text(
            text = "${stringResource(R.string.speed_max_label)} ${maxSpeedKmh.roundToInt()}",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = SilverSecondary
        )
    }
}

@Composable
private fun AccelGForceBar(
    accelerationG: Float,
    animatedAccelG: Float,
    trackColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.speed_accel_label),
            style = MaterialTheme.typography.labelSmall,
            color = SilverMuted
        )

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(5.dp)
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
                    color = if (isAccel) EmeraldAccent else AmberSignal,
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
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = SilverSecondary,
            modifier = Modifier.width(42.dp)
        )
    }
}
