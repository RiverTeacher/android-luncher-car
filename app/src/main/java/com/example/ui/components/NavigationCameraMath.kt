package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.abs

/**
 * Pure navigation camera math for the third-person aerial 3D chase view:
 * - Speed-based dynamic auto-zoom with smooth damping
 * - Shortest-arc heading interpolation
 * - Lower-third viewport focal padding so the driver sees far ahead
 * - Ground-plane glowing 3D-feel vehicle triangle marker bitmap
 */
object NavigationCameraMath {

    const val CHASE_TILT_DEGREES = 60.0
    const val MIN_SPEED_ZOOM = 14.3
    const val MAX_SPEED_ZOOM = 17.5

    /**
     * Maps current driving speed (km/h) to a smooth, continuous target zoom level:
     * - 0..20 km/h   -> 17.5 (close street & 3D building detail)
     * - 20..50 km/h  -> 17.5 .. 16.4 (urban driving)
     * - 50..80 km/h  -> 16.4 .. 15.3 (arterial / bypass)
     * - 80..120 km/h -> 15.3 .. 14.3 (expressway horizon)
     */
    fun targetZoomForSpeed(speedKmh: Float): Double {
        val v = speedKmh.coerceAtLeast(0f).toDouble()
        return when {
            v <= 20.0 -> 17.5
            v <= 50.0 -> lerp(17.5, 16.4, (v - 20.0) / 30.0)
            v <= 80.0 -> lerp(16.4, 15.3, (v - 50.0) / 30.0)
            v <= 120.0 -> lerp(15.3, 14.3, (v - 80.0) / 40.0)
            else -> MIN_SPEED_ZOOM
        }
    }

    /**
     * Computes top viewport padding (in pixels) that pushes the camera focal point into
     * the lower third of the map view, giving a sweeping third-person forward view.
     */
    fun chaseTopPaddingPx(mapHeightPx: Int): Double {
        if (mapHeightPx <= 0) return 0.0
        return (mapHeightPx * 0.36).coerceIn(32.0, mapHeightPx * 0.44)
    }

    /**
     * Normalizes an angle to [0, 360).
     */
    fun normalizeBearing(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0

    /**
     * Shortest signed angular delta in [-180, 180] from [fromDeg] to [toDeg].
     */
    fun shortestAngleDelta(fromDeg: Double, toDeg: Double): Double {
        return ((toDeg - fromDeg + 540.0) % 360.0) - 180.0
    }

    private fun lerp(start: Double, end: Double, fraction: Double): Double {
        val t = fraction.coerceIn(0.0, 1.0)
        return start + (end - start) * t
    }

    /**
     * Renders a crisp, high-contrast directional vehicle triangle chevron designed to lie
     * flush on the bright Liberty 3D ground plane (ICON_PITCH_ALIGNMENT_MAP) under a 60° chase camera:
     * deep-navy outer frame + grounded drop shadow + vivid cyan-to-emerald chevron + white center spine.
     */
    fun createGroundVehicleTriangleBitmap(): Bitmap {
        val size = 168
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = size / 2f
        val cy = size / 2f

        // 1. Subtle cyan-emerald ground glow halo visible on light streets
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                size * 0.46f,
                intArrayOf(
                    AndroidColor.argb(120, 6, 182, 212),
                    AndroidColor.argb(60, 16, 185, 129),
                    AndroidColor.argb(0, 16, 185, 129)
                ),
                floatArrayOf(0.0f, 0.50f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, size * 0.46f, haloPaint)

        // 2. Crisp deep-navy precision locator ring
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(150, 11, 21, 40)
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
        }
        canvas.drawCircle(cx, cy, size * 0.35f, ringPaint)

        // 3. Soft elevated drop shadow under chevron for 3D hover separation
        val shadowPath = buildChevronPath(cx, cy + 8f, size * 0.32f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(125, 8, 15, 30)
            style = Paint.Style.FILL
        }
        canvas.drawPath(shadowPath, shadowPaint)

        // 4. Bold deep-navy outer frame so chevron stands out over white roads & orange arterials
        val chevronPath = buildChevronPath(cx, cy, size * 0.31f)
        val navyBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(11, 21, 40)
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(chevronPath, navyBorderPaint)

        // 5. Vivid cyan-to-emerald metallic triangle body
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx,
                cy - size * 0.33f,
                cx,
                cy + size * 0.28f,
                AndroidColor.rgb(34, 211, 238), // Bright Cyan
                AndroidColor.rgb(16, 185, 129), // Rich Emerald
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawPath(chevronPath, fillPaint)

        // 6. Crisp pure-white inner directional highlight core pointing forward
        val innerPath = buildChevronPath(cx, cy + 3f, size * 0.14f)
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawPath(innerPath, innerPaint)

        return bitmap
    }

    private fun buildChevronPath(cx: Float, cy: Float, radius: Float): Path {
        return Path().apply {
            moveTo(cx, cy - radius * 1.12f)               // Sharp nose pointing forward (Up = 0°)
            lineTo(cx + radius * 0.88f, cy + radius * 0.85f) // Right wing tip
            lineTo(cx, cy + radius * 0.38f)               // Recessed tail notch
            lineTo(cx - radius * 0.88f, cy + radius * 0.85f) // Left wing tip
            close()
        }
    }
}

/**
 * Stateful smoother for chase-camera zoom and bearing so speed fluctuations never cause
 * jarring camera pulsing while driving.
 */
class ChaseCameraSmoother {
    var smoothedZoom: Double = NavigationCameraMath.MAX_SPEED_ZOOM
        private set
    var smoothedBearing: Double = 0.0
        private set
    private var initialized: Boolean = false

    fun update(speedKmh: Float, rawBearingDeg: Float, snapImmediately: Boolean = false): Pair<Double, Double> {
        val targetZoom = NavigationCameraMath.targetZoomForSpeed(speedKmh)
        val targetBearing = NavigationCameraMath.normalizeBearing(rawBearingDeg.toDouble())

        if (!initialized || snapImmediately) {
            initialized = true
            smoothedZoom = targetZoom
            smoothedBearing = targetBearing
            return smoothedZoom to smoothedBearing
        }

        // Low-pass filter with small deadband on zoom to eliminate speed-noise pulsing
        val zoomDiff = targetZoom - smoothedZoom
        if (abs(zoomDiff) > 0.03) {
            smoothedZoom += zoomDiff * 0.22
        }

        val bearingDelta = NavigationCameraMath.shortestAngleDelta(smoothedBearing, targetBearing)
        if (abs(bearingDelta) > 0.8) {
            smoothedBearing = NavigationCameraMath.normalizeBearing(smoothedBearing + bearingDelta * 0.45)
        }

        return smoothedZoom to smoothedBearing
    }
}
