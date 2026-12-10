package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.telemetry.GpsStatus
import com.example.data.telemetry.TelemetryState
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

private const val DEFAULT_TOKYO_LAT = 35.681236
private const val DEFAULT_TOKYO_LON = 139.767125
private const val DEFAULT_ZOOM = 15.5

@SuppressLint("ClickableViewAccessibility")
@Composable
fun CockpitMapPanel(
    telemetry: TelemetryState,
    isFollowEnabled: Boolean,
    recenterToken: Int,
    isFullscreen: Boolean,
    onSetFollowEnabled: (Boolean) -> Unit,
    onToggleFullscreen: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember(context) {
        configureOsmdroid(context)
        MapView(context).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 19.0
            // Standard OpenStreetMap white tiles (no API key required)
            setTileSource(TileSourceFactory.MAPNIK)
            controller.setZoom(DEFAULT_ZOOM)
            controller.setCenter(GeoPoint(DEFAULT_TOKYO_LAT, DEFAULT_TOKYO_LON))
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_MOVE) {
                    onSetFollowEnabled(false)
                }
                false
            }
        }
    }

    val vehicleMarker = remember(mapView) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = createVehicleMarkerDrawable(context)
            title = context.getString(R.string.map_title)
            setInfoWindow(null)
        }.also { marker ->
            mapView.overlays.add(marker)
        }
    }

    var lastAppliedRecenterToken by remember { mutableStateOf(-1) }
    var hasCenteredOnce by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    CockpitPanel(
        modifier = modifier,
        cornerRadius = 24.dp,
        borderColor = MaterialTheme.colorScheme.outline
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
        ) {
            val compactControls = maxHeight < 360.dp
            val controlSize = if (compactControls) 44.dp else 48.dp
            val controlSpacing = if (compactControls) 6.dp else 10.dp

            AndroidView(
                factory = { mapView },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("cockpit_map_view"),
                update = { view ->
                    val lat = telemetry.latitude
                    val lon = telemetry.longitude
                    if (lat != null && lon != null) {
                        val point = GeoPoint(lat, lon)
                        vehicleMarker.position = point
                        vehicleMarker.rotation = -telemetry.bearing
                        vehicleMarker.setVisible(true)

                        val recenterRequested = lastAppliedRecenterToken != recenterToken
                        if (recenterRequested) {
                            lastAppliedRecenterToken = recenterToken
                        }

                        if (!hasCenteredOnce) {
                            hasCenteredOnce = true
                            view.controller.setZoom(16.0)
                            view.controller.setCenter(point)
                        } else if (isFollowEnabled || recenterRequested) {
                            if (recenterRequested && view.zoomLevelDouble < 15.0) {
                                view.controller.setZoom(16.0)
                            }
                            view.controller.animateTo(point)
                        }
                        view.invalidate()
                    } else {
                        vehicleMarker.setVisible(false)
                    }
                }
            )

            // Top-left dark HUD GPS Telemetry Pill (high legibility over bright map)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (statusColor, statusIcon, statusText) = when (telemetry.gpsStatus) {
                    GpsStatus.LOCKED -> Triple(
                        MaterialTheme.colorScheme.tertiary,
                        Icons.Rounded.GpsFixed,
                        if (telemetry.latitude != null && telemetry.longitude != null) {
                            String.format(
                                "%.4f, %.4f",
                                telemetry.latitude,
                                telemetry.longitude
                            )
                        } else {
                            stringResource(R.string.speed_gps_locked)
                        }
                    )
                    GpsStatus.SEARCHING -> Triple(
                        MaterialTheme.colorScheme.secondary,
                        Icons.Rounded.GpsNotFixed,
                        stringResource(R.string.map_locating)
                    )
                    GpsStatus.PERMISSION_REQUIRED -> Triple(
                        MaterialTheme.colorScheme.error,
                        Icons.Rounded.LocationOff,
                        stringResource(R.string.speed_gps_denied)
                    )
                }

                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Right-side floating controls (RHD driver-friendly placement)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(controlSpacing),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MapControlButton(
                    onClick = onToggleFullscreen,
                    contentDescription = stringResource(
                        if (isFullscreen) R.string.map_fullscreen_exit else R.string.map_fullscreen_enter
                    ),
                    active = isFullscreen,
                    size = controlSize,
                    testTag = "map_fullscreen_button"
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                        contentDescription = null
                    )
                }

                MapControlButton(
                    onClick = { mapView.controller.zoomIn() },
                    contentDescription = stringResource(R.string.map_zoom_in),
                    active = false,
                    size = controlSize,
                    testTag = "map_zoom_in_button"
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                }

                MapControlButton(
                    onClick = { mapView.controller.zoomOut() },
                    contentDescription = stringResource(R.string.map_zoom_out),
                    active = false,
                    size = controlSize,
                    testTag = "map_zoom_out_button"
                ) {
                    Icon(imageVector = Icons.Rounded.Remove, contentDescription = null)
                }

                MapControlButton(
                    onClick = { onSetFollowEnabled(true) },
                    contentDescription = stringResource(R.string.map_recenter),
                    active = isFollowEnabled,
                    size = controlSize,
                    testTag = "map_recenter_button"
                ) {
                    Icon(imageVector = Icons.Rounded.MyLocation, contentDescription = null)
                }
            }

            // Location permission request overlay banner if needed
            if (!telemetry.hasLocationPermission) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.map_permission_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.map_permission_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onRequestLocationPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("grant_location_button")
                    ) {
                        Text(
                            text = stringResource(R.string.map_permission_button),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapControlButton(
    onClick: () -> Unit,
    contentDescription: String,
    active: Boolean,
    size: Dp,
    testTag: String,
    content: @Composable () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(size)
            .border(
                width = 1.dp,
                color = if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)
                },
                shape = CircleShape
            )
            .testTag(testTag),
        shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (active) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
            },
            contentColor = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(22.dp)
        ) {
            content()
        }
    }
}

private fun configureOsmdroid(context: Context) {
    val config = Configuration.getInstance()
    config.userAgentValue = context.packageName
    val osmBase = File(context.cacheDir, "osmdroid").apply { mkdirs() }
    val tileCache = File(osmBase, "tiles").apply { mkdirs() }
    config.osmdroidBasePath = osmBase
    config.osmdroidTileCache = tileCache
}

private fun createVehicleMarkerDrawable(context: Context): BitmapDrawable {
    val size = 84
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f

    // Outer cyan glow halo
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(75, 14, 165, 233)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, size * 0.44f, haloPaint)

    // Dark cockpit base ring for strong contrast on white OSM tiles
    val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.rgb(10, 13, 18)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, size * 0.30f, basePaint)

    // Cyan stroke ring
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.rgb(56, 189, 248)
        style = Paint.Style.STROKE
        strokeWidth = 4.5f
    }
    canvas.drawCircle(cx, cy, size * 0.30f, ringPaint)

    // Upward directional chevron arrow
    val arrowPath = Path().apply {
        moveTo(cx, cy - size * 0.19f)
        lineTo(cx + size * 0.14f, cy + size * 0.14f)
        lineTo(cx, cy + size * 0.06f)
        lineTo(cx - size * 0.14f, cy + size * 0.14f)
        close()
    }
    val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.rgb(245, 158, 11)
        style = Paint.Style.FILL
    }
    canvas.drawPath(arrowPath, arrowPaint)

    return BitmapDrawable(context.resources, bitmap)
}
