package com.example.ui.components

import android.content.Context
import android.graphics.Color as AndroidColor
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
import androidx.compose.material.icons.rounded.Navigation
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CarbonObsidian
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GlassFillBottom
import com.example.ui.theme.GlassFillTop
import com.example.ui.theme.GlassSpecularEdge
import com.example.ui.theme.GlassSpecularTop
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverPrimary
import com.example.ui.theme.SilverSecondary
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionBase
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionColor
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionHeight
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionOpacity
import org.maplibre.android.style.layers.PropertyFactory.fillExtrusionVerticalGradient
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconPitchAlignment
import org.maplibre.android.style.layers.PropertyFactory.iconRotate
import org.maplibre.android.style.layers.PropertyFactory.iconRotationAlignment
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.VectorSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.Point

private const val DEFAULT_TOKYO_LAT = 35.681236
private const val DEFAULT_TOKYO_LON = 139.767125

// OpenFreeMap zero-API-key dark vector map styles
private const val STYLE_OPENFREEMAP_DARK = "https://tiles.openfreemap.org/styles/dark"
private const val STYLE_OPENFREEMAP_FIORD = "https://tiles.openfreemap.org/styles/fiord"

private const val BUILDINGS_3D_LAYER_ID = "drivedeck-3d-buildings"
private const val VEHICLE_SOURCE_ID = "drivedeck-vehicle-source"
private const val VEHICLE_ICON_ID = "drivedeck-vehicle-icon"
private const val VEHICLE_LAYER_ID = "drivedeck-vehicle-layer"

@Composable
fun CockpitMapPanel(
    telemetry: TelemetryState,
    isFollowEnabled: Boolean,
    autoResumeSecondsRemaining: Int?,
    recenterToken: Int,
    isFullscreen: Boolean,
    onSetFollowEnabled: (Boolean) -> Unit,
    onMapUserInteraction: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentOnUserInteraction by rememberUpdatedState(onMapUserInteraction)
    val cameraSmoother = remember { ChaseCameraSmoother() }

    // Ensure MapLibre native SDK is initialized before creating MapView
    val mapView = remember(context) {
        ensureMapLibreInitialized(context)
        MapView(context).apply {
            setBackgroundColor(AndroidColor.rgb(7, 9, 14))
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }
    var usedFallbackStyle by remember { mutableStateOf(false) }
    var hasSnappedToGpsOnce by remember { mutableStateOf(false) }
    var lastAppliedRecenterToken by remember { mutableIntStateOf(-1) }
    var lastCameraUpdateMs by remember { mutableStateOf(0L) }
    var mapViewportHeightPx by remember { mutableIntStateOf(0) }

    // Wire MapView lifecycle cleanly even when composed after ON_RESUME
    DisposableEffect(lifecycleOwner, mapView) {
        var started = false
        var resumed = false

        mapView.onCreate(null)

        fun syncToState(state: Lifecycle.State) {
            if (state.isAtLeast(Lifecycle.State.STARTED) && !started) {
                mapView.onStart()
                started = true
            }
            if (state.isAtLeast(Lifecycle.State.RESUMED) && !resumed) {
                mapView.onResume()
                resumed = true
            }
        }

        syncToState(lifecycleOwner.lifecycle.currentState)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (!started) {
                    mapView.onStart()
                    started = true
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (!started) {
                        mapView.onStart()
                        started = true
                    }
                    if (!resumed) {
                        mapView.onResume()
                        resumed = true
                    }
                }
                Lifecycle.Event.ON_PAUSE -> if (resumed) {
                    mapView.onPause()
                    resumed = false
                }
                Lifecycle.Event.ON_STOP -> if (started) {
                    mapView.onStop()
                    started = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (resumed) {
                mapView.onPause()
                resumed = false
            }
            if (started) {
                mapView.onStop()
                started = false
            }
            mapView.onDestroy()
        }
    }

    // Initialize MapLibreMap instance, dark vector style, 3D buildings, and ground vehicle marker
    LaunchedEffect(mapView) {
        mapView.addOnDidFailLoadingMapListener {
            val map = mapLibreMap ?: return@addOnDidFailLoadingMapListener
            if (!usedFallbackStyle) {
                usedFallbackStyle = true
                loadDark3dStyle(map, STYLE_OPENFREEMAP_FIORD) {
                    styleReady = true
                }
            }
        }

        mapView.getMapAsync { map ->
            mapLibreMap = map
            map.uiSettings.apply {
                isCompassEnabled = false
                isLogoEnabled = false
                isAttributionEnabled = false
                isTiltGesturesEnabled = true
                isRotateGesturesEnabled = true
                isZoomGesturesEnabled = true
                isScrollGesturesEnabled = true
            }
            map.setMinZoomPreference(4.0)
            map.setMaxZoomPreference(19.5)

            // Pause auto-follow ONLY on genuine user gestures (never on programmatic animations)
            map.addOnCameraMoveStartedListener { reason ->
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                    currentOnUserInteraction()
                }
            }

            // Initial third-person 3D chase camera before GPS locks
            val initialLat = telemetry.latitude ?: DEFAULT_TOKYO_LAT
            val initialLon = telemetry.longitude ?: DEFAULT_TOKYO_LON
            val initialTopPad = NavigationCameraMath.chaseTopPaddingPx(mapView.height)
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(initialLat, initialLon))
                .zoom(NavigationCameraMath.targetZoomForSpeed(telemetry.speedKmh))
                .tilt(NavigationCameraMath.CHASE_TILT_DEGREES)
                .bearing(telemetry.bearing.toDouble())
                .padding(0.0, initialTopPad, 0.0, 0.0)
                .build()

            loadDark3dStyle(map, STYLE_OPENFREEMAP_DARK) {
                styleReady = true
            }
        }
    }

    // Drive ground-plane vehicle marker and smooth 3D chase-camera updates
    LaunchedEffect(
        mapLibreMap,
        styleReady,
        telemetry.latitude,
        telemetry.longitude,
        telemetry.bearing,
        telemetry.speedKmh,
        isFollowEnabled,
        recenterToken,
        isFullscreen,
        mapViewportHeightPx
    ) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val lat = telemetry.latitude ?: DEFAULT_TOKYO_LAT
        val lon = telemetry.longitude ?: DEFAULT_TOKYO_LON
        val hasRealGps = telemetry.latitude != null && telemetry.longitude != null

        // 1. Update ground-projected vehicle triangle GeoJSON marker
        if (styleReady) {
            map.getStyle { style ->
                val source = style.getSourceAs<GeoJsonSource>(VEHICLE_SOURCE_ID)
                if (source != null) {
                    val feature = Feature.fromGeometry(Point.fromLngLat(lon, lat)).apply {
                        addNumberProperty("bearing", telemetry.bearing.toDouble())
                    }
                    source.setGeoJson(feature)
                }
            }
        }

        // 2. Drive third-person chase camera when follow mode is active or recenter triggered
        val recenterRequested = lastAppliedRecenterToken != recenterToken
        if (recenterRequested) {
            lastAppliedRecenterToken = recenterToken
        }

        if (!isFollowEnabled && !recenterRequested) return@LaunchedEffect

        val nowMs = System.currentTimeMillis()
        val isInitialGpsSnap = hasRealGps && !hasSnappedToGpsOnce
        if (isInitialGpsSnap) {
            hasSnappedToGpsOnce = true
        }

        // Throttle routine animations slightly to keep 60fps camera motion silky smooth
        if (!isInitialGpsSnap && !recenterRequested && (nowMs - lastCameraUpdateMs) < 220L) {
            return@LaunchedEffect
        }
        lastCameraUpdateMs = nowMs

        val (targetZoom, targetBearing) = cameraSmoother.update(
            speedKmh = telemetry.speedKmh,
            rawBearingDeg = telemetry.bearing,
            snapImmediately = isInitialGpsSnap || recenterRequested
        )

        val effectiveHeightPx = if (mapViewportHeightPx > 0) mapViewportHeightPx else mapView.height
        val topPad = NavigationCameraMath.chaseTopPaddingPx(effectiveHeightPx)
        val cameraPosition = CameraPosition.Builder()
            .target(LatLng(lat, lon))
            .zoom(targetZoom)
            .tilt(NavigationCameraMath.CHASE_TILT_DEGREES)
            .bearing(targetBearing)
            .padding(0.0, topPad, 0.0, 0.0)
            .build()

        val update = CameraUpdateFactory.newCameraPosition(cameraPosition)
        if (isInitialGpsSnap) {
            map.moveCamera(update)
        } else {
            val durationMs = if (recenterRequested) 650 else 360
            map.animateCamera(update, durationMs)
        }
    }

    CockpitPanel(
        modifier = modifier,
        cornerRadius = 24.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
                .background(CarbonObsidian)
        ) {
            val compactControls = maxHeight < 360.dp
            val controlSize = if (compactControls) 44.dp else 48.dp
            val controlSpacing = if (compactControls) 6.dp else 10.dp

            AndroidView(
                factory = { mapView },
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { size -> mapViewportHeightPx = size.height }
                    .testTag("cockpit_map_view")
            )

            // Subtle top-edge horizon atmosphere fade so map melts into the frosted bezel
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to CarbonObsidian.copy(alpha = 0.55f),
                                0.14f to Color.Transparent,
                                0.88f to Color.Transparent,
                                1.0f to CarbonObsidian.copy(alpha = 0.38f)
                            )
                        )
                    )
            )

            // Top-Left Frosted Glass Telemetry & 3D Chase Status HUD
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xD6121722),
                                    Color(0xE6090D14)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(listOf(GlassSpecularTop, GlassSpecularEdge)),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (statusColor, statusIcon, statusText) = when (telemetry.gpsStatus) {
                        GpsStatus.LOCKED -> Triple(
                            EmeraldAccent,
                            Icons.Rounded.GpsFixed,
                            if (telemetry.latitude != null && telemetry.longitude != null) {
                                String.format("%.4f, %.4f", telemetry.latitude, telemetry.longitude)
                            } else {
                                stringResource(R.string.speed_gps_locked)
                            }
                        )
                        GpsStatus.SEARCHING -> Triple(
                            AmberSignal,
                            Icons.Rounded.GpsNotFixed,
                            stringResource(R.string.map_locating)
                        )
                        GpsStatus.PERMISSION_REQUIRED -> Triple(
                            CoralAlert,
                            Icons.Rounded.LocationOff,
                            stringResource(R.string.speed_gps_denied)
                        )
                    }

                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = PureWhite
                    )
                }

                // 3D Chase Mode / Auto-Resume Countdown Pill
                val badgeAccent = if (isFollowEnabled) EmeraldAccent else AmberSignal
                val badgeText = if (isFollowEnabled) {
                    stringResource(R.string.map_chase_3d_active)
                } else {
                    val secs = autoResumeSecondsRemaining ?: 10
                    stringResource(R.string.map_auto_resume_countdown, secs)
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xD6101824),
                                    Color(0xE6080C12)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = badgeAccent.copy(alpha = 0.52f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                        .testTag("map_chase_status_pill"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        tint = badgeAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = PureWhite
                    )
                }
            }

            // Right-Side Frosted Glass RHD Map Controls
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(controlSpacing),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassMapControlButton(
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

                GlassMapControlButton(
                    onClick = {
                        onMapUserInteraction()
                        mapLibreMap?.animateCamera(CameraUpdateFactory.zoomIn(), 260)
                    },
                    contentDescription = stringResource(R.string.map_zoom_in),
                    active = false,
                    size = controlSize,
                    testTag = "map_zoom_in_button"
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                }

                GlassMapControlButton(
                    onClick = {
                        onMapUserInteraction()
                        mapLibreMap?.animateCamera(CameraUpdateFactory.zoomOut(), 260)
                    },
                    contentDescription = stringResource(R.string.map_zoom_out),
                    active = false,
                    size = controlSize,
                    testTag = "map_zoom_out_button"
                ) {
                    Icon(imageVector = Icons.Rounded.Remove, contentDescription = null)
                }

                GlassMapControlButton(
                    onClick = { onSetFollowEnabled(true) },
                    contentDescription = stringResource(R.string.map_recenter),
                    active = isFollowEnabled,
                    highlightAmber = !isFollowEnabled,
                    size = controlSize,
                    testTag = "map_recenter_button"
                ) {
                    Icon(imageVector = Icons.Rounded.MyLocation, contentDescription = null)
                }
            }

            if (!telemetry.hasLocationPermission) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(listOf(GlassFillTop, GlassFillBottom))
                        )
                        .border(
                            width = 1.dp,
                            color = EmeraldAccent.copy(alpha = 0.55f),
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
                            color = PureWhite
                        )
                        Text(
                            text = stringResource(R.string.map_permission_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverSecondary
                        )
                    }
                    Button(
                        onClick = onRequestLocationPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PureWhite,
                            contentColor = CarbonObsidian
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
private fun GlassMapControlButton(
    onClick: () -> Unit,
    contentDescription: String,
    active: Boolean,
    highlightAmber: Boolean = false,
    size: Dp,
    testTag: String,
    content: @Composable () -> Unit
) {
    val borderColors = when {
        active -> listOf(EmeraldAccent, EmeraldAccent.copy(alpha = 0.5f))
        highlightAmber -> listOf(AmberSignal, AmberSignal.copy(alpha = 0.45f))
        else -> listOf(GlassSpecularTop, GlassSpecularEdge)
    }
    val containerColor = when {
        active -> EmeraldContainer.copy(alpha = 0.92f)
        highlightAmber -> Color(0xE0241A0E)
        else -> Color(0xD60E131D)
    }
    val contentColor = when {
        active -> EmeraldAccent
        highlightAmber -> AmberSignal
        else -> SilverPrimary
    }

    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(borderColors),
                shape = CircleShape
            )
            .testTag(testTag),
        shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(21.dp)
        ) {
            content()
        }
    }
}

private var mapLibreInitialized = false

private fun ensureMapLibreInitialized(context: Context) {
    if (!mapLibreInitialized) {
        MapLibre.getInstance(context.applicationContext)
        mapLibreInitialized = true
    }
}

/**
 * Loads an OpenFreeMap zero-API-key dark vector style and enriches it with:
 * 1. Dark 3D extruded buildings (FillExtrusionLayer inserted below text labels)
 * 2. Ground-plane glowing directional vehicle triangle (GeoJsonSource + SymbolLayer)
 */
private fun loadDark3dStyle(
    map: MapLibreMap,
    styleUri: String,
    onLoaded: () -> Unit
) {
    map.setStyle(Style.Builder().fromUri(styleUri)) { style ->
        add3dBuildingsLayer(style)
        addVehicleTriangleLayer(style)
        onLoaded()
    }
}

private fun add3dBuildingsLayer(style: Style) {
    if (style.getLayer(BUILDINGS_3D_LAYER_ID) != null) return

    val vectorSourceId = style.sources
        .filterIsInstance<VectorSource>()
        .firstOrNull()
        ?.id
        ?: "openmaptiles"

    val buildingHeightExpr = Expression.coalesce(
        Expression.get("render_height"),
        Expression.literal(10)
    )
    val buildingBaseExpr = Expression.coalesce(
        Expression.get("render_min_height"),
        Expression.literal(0)
    )
    val buildingColorExpr = Expression.interpolate(
        Expression.linear(),
        buildingHeightExpr,
        Expression.stop(0, Expression.color(AndroidColor.rgb(26, 34, 48))),
        Expression.stop(35, Expression.color(AndroidColor.rgb(36, 48, 68))),
        Expression.stop(100, Expression.color(AndroidColor.rgb(50, 68, 94)))
    )

    val extrusionLayer = FillExtrusionLayer(BUILDINGS_3D_LAYER_ID, vectorSourceId).apply {
        sourceLayer = "building"
        minZoom = 13.5f
        setProperties(
            fillExtrusionColor(buildingColorExpr),
            fillExtrusionHeight(buildingHeightExpr),
            fillExtrusionBase(buildingBaseExpr),
            fillExtrusionOpacity(0.84f),
            fillExtrusionVerticalGradient(true)
        )
    }

    // Insert below the first symbol/label layer so road and city names stay readable above 3D buildings
    val firstSymbolLayerId = style.layers.firstOrNull { it is SymbolLayer }?.id
    if (firstSymbolLayerId != null) {
        style.addLayerBelow(extrusionLayer, firstSymbolLayerId)
    } else {
        style.addLayer(extrusionLayer)
    }
}

private fun addVehicleTriangleLayer(style: Style) {
    if (style.getImage(VEHICLE_ICON_ID) == null) {
        style.addImage(VEHICLE_ICON_ID, NavigationCameraMath.createGroundVehicleTriangleBitmap())
    }

    if (style.getSource(VEHICLE_SOURCE_ID) == null) {
        val initialFeature = Feature.fromGeometry(
            Point.fromLngLat(DEFAULT_TOKYO_LON, DEFAULT_TOKYO_LAT)
        ).apply {
            addNumberProperty("bearing", 0.0)
        }
        style.addSource(GeoJsonSource(VEHICLE_SOURCE_ID, initialFeature))
    }

    if (style.getLayer(VEHICLE_LAYER_ID) == null) {
        val vehicleLayer = SymbolLayer(VEHICLE_LAYER_ID, VEHICLE_SOURCE_ID).apply {
            setProperties(
                iconImage(VEHICLE_ICON_ID),
                iconSize(0.72f),
                iconAllowOverlap(true),
                iconIgnorePlacement(true),
                iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                iconRotate(Expression.get("bearing"))
            )
        }
        style.addLayer(vehicleLayer)
    }
}
