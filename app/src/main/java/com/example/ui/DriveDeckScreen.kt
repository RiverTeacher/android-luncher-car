package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.components.AppDrawerOverlay
import com.example.ui.components.ClockWeatherRow
import com.example.ui.components.CockpitMapPanel
import com.example.ui.components.CompactBottomQuickDock
import com.example.ui.components.MediaControlCard
import com.example.ui.components.RhdVerticalQuickDock
import com.example.ui.components.SettingsOverlay
import com.example.ui.components.SpeedometerCard
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraIndigo
import com.example.ui.theme.AuroraTeal
import com.example.ui.theme.CarbonObsidian

@Composable
fun DriveDeckScreen(
    uiState: DashboardUiState,
    onRequestLocationPermission: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onRefreshWeather: () -> Unit,
    onResetMaxSpeed: () -> Unit,
    onMediaAppTap: () -> Unit,
    onMediaPrevious: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaSeekTo: (Long) -> Unit,
    onMediaVolumeChange: (Float) -> Unit,
    onMediaToggleMute: () -> Unit,
    onSetMapFollow: (Boolean) -> Unit,
    onMapUserInteraction: () -> Unit,
    onToggleMapFullscreen: () -> Unit,
    onHomeClick: () -> Unit,
    onAppDrawerClick: () -> Unit,
    onCloseAppDrawer: () -> Unit,
    onSettingsClick: () -> Unit,
    onOpenDrivingAppsPicker: () -> Unit,
    onOpenMusicAppPicker: () -> Unit,
    onToggleRegisteredDrivingApp: (String) -> Unit,
    onSelectPreferredMusicApp: (String?) -> Unit,
    onNavigateSettingsBack: () -> Unit,
    onCloseSettings: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onTogglePinApp: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSettingsSearchQueryChange: (String) -> Unit
) {
    BackHandler(enabled = uiState.isMapFullscreen && !uiState.isAppDrawerOpen && !uiState.isSettingsOpen) {
        onToggleMapFullscreen()
    }

    // Deep Carbon canvas with subtle multi-point atmospheric aurora lighting behind frosted glass panels
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonObsidian)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(AuroraTeal.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.14f),
                        radius = size.maxDimension * 0.65f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(AuroraEmerald.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.82f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(AuroraIndigo.copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(size.width * 0.72f, size.height * 0.22f),
                        radius = size.maxDimension * 0.48f
                    )
                )
            }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideCockpit = maxWidth >= 640.dp
            val isCompactHeight = maxHeight < 500.dp
            // Show seekbar & volume slider only when vertical screen budget comfortably allows them
            val showMediaSeekBar = maxHeight >= 520.dp
            val showMediaVolume = maxHeight >= 640.dp

            if (isWideCockpit) {
                val outerPadH = if (isCompactHeight) 10.dp else 14.dp
                val outerPadV = if (isCompactHeight) 8.dp else 12.dp
                val colSpacing = if (isCompactHeight) 10.dp else 14.dp
                val cardSpacing = if (isCompactHeight) 8.dp else 12.dp

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = outerPadH, vertical = outerPadV),
                    horizontalArrangement = Arrangement.spacedBy(colSpacing)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(colSpacing)
                        ) {
                            // Hero 3D Chase Map Panel (Left, Dark OpenFreeMap 3D in Glass Bezel)
                            CockpitMapPanel(
                                telemetry = uiState.telemetry,
                                isFollowEnabled = uiState.isMapFollowEnabled,
                                autoResumeSecondsRemaining = uiState.mapAutoResumeSecondsRemaining,
                                recenterToken = uiState.mapRecenterToken,
                                isFullscreen = uiState.isMapFullscreen,
                                onSetFollowEnabled = onSetMapFollow,
                                onMapUserInteraction = onMapUserInteraction,
                                onToggleFullscreen = onToggleMapFullscreen,
                                onRequestLocationPermission = onRequestLocationPermission,
                                modifier = Modifier
                                    .weight(if (uiState.isMapFullscreen) 1f else 0.52f)
                                    .fillMaxHeight()
                            )

                            // Driver-Side Glass Dashboard Column
                            if (!uiState.isMapFullscreen) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.48f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(cardSpacing)
                                ) {
                                    ClockWeatherRow(
                                        clock = uiState.clock,
                                        weather = uiState.weather,
                                        onRefreshWeather = onRefreshWeather,
                                        compact = isCompactHeight
                                    )

                                    SpeedometerCard(
                                        telemetry = uiState.telemetry,
                                        onResetMaxSpeed = onResetMaxSpeed,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .heightIn(min = 84.dp)
                                    )

                                    MediaControlCard(
                                        media = uiState.media,
                                        elapsedMs = uiState.mediaElapsedMs,
                                        preferredMusicAppName = uiState.preferredMusicApp?.label,
                                        onOpenMusicApp = onMediaAppTap,
                                        onPrevious = onMediaPrevious,
                                        onPlayPause = onMediaPlayPause,
                                        onNext = onMediaNext,
                                        onSeekTo = onMediaSeekTo,
                                        onVolumeChange = onMediaVolumeChange,
                                        onToggleMute = onMediaToggleMute,
                                        onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                                        showSeekBar = showMediaSeekBar,
                                        showVolumeSlider = showMediaVolume,
                                        compact = isCompactHeight,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isAppDrawerOpen,
                            enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
                                slideInHorizontally(
                                    initialOffsetX = { it / 5 },
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                ),
                            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                slideOutHorizontally(
                                    targetOffsetX = { it / 5 },
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                )
                        ) {
                            AppDrawerOverlay(
                                apps = uiState.filteredDrivingApps,
                                totalRegisteredCount = uiState.registeredDrivingApps.size,
                                pinnedPackageNames = uiState.pinnedPackageNames,
                                searchQuery = uiState.appSearchQuery,
                                isLoading = uiState.isLoadingApps,
                                onSearchQueryChange = onSearchQueryChange,
                                onLaunchApp = onLaunchApp,
                                onTogglePin = onTogglePinApp,
                                onManageDrivingApps = onOpenDrivingAppsPicker,
                                onClose = onCloseAppDrawer
                            )
                        }
                    }

                    // Far-Right RHD Frosted Quick Dock
                    RhdVerticalQuickDock(
                        pinnedApps = uiState.pinnedApps,
                        isHomeActive = !uiState.isAppDrawerOpen && !uiState.isSettingsOpen,
                        isAppDrawerOpen = uiState.isAppDrawerOpen,
                        isSettingsOpen = uiState.isSettingsOpen,
                        onHomeClick = onHomeClick,
                        onAppDrawerClick = {
                            if (uiState.isAppDrawerOpen) onCloseAppDrawer() else onAppDrawerClick()
                        },
                        onLaunchApp = onLaunchApp,
                        onSettingsClick = {
                            if (uiState.isSettingsOpen) onCloseSettings() else onSettingsClick()
                        }
                    )
                }
            } else {
                // Compact / Portrait Adaptive Layout (scrollable, full media controls)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ClockWeatherRow(
                                clock = uiState.clock,
                                weather = uiState.weather,
                                onRefreshWeather = onRefreshWeather
                            )

                            CockpitMapPanel(
                                telemetry = uiState.telemetry,
                                isFollowEnabled = uiState.isMapFollowEnabled,
                                autoResumeSecondsRemaining = uiState.mapAutoResumeSecondsRemaining,
                                recenterToken = uiState.mapRecenterToken,
                                isFullscreen = uiState.isMapFullscreen,
                                onSetFollowEnabled = onSetMapFollow,
                                onMapUserInteraction = onMapUserInteraction,
                                onToggleFullscreen = onToggleMapFullscreen,
                                onRequestLocationPermission = onRequestLocationPermission,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (uiState.isMapFullscreen) 500.dp else 260.dp)
                            )

                            if (!uiState.isMapFullscreen) {
                                SpeedometerCard(
                                    telemetry = uiState.telemetry,
                                    onResetMaxSpeed = onResetMaxSpeed,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(215.dp)
                                )

                                MediaControlCard(
                                    media = uiState.media,
                                    elapsedMs = uiState.mediaElapsedMs,
                                    preferredMusicAppName = uiState.preferredMusicApp?.label,
                                    onOpenMusicApp = onMediaAppTap,
                                    onPrevious = onMediaPrevious,
                                    onPlayPause = onMediaPlayPause,
                                    onNext = onMediaNext,
                                    onSeekTo = onMediaSeekTo,
                                    onVolumeChange = onMediaVolumeChange,
                                    onToggleMute = onMediaToggleMute,
                                    onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                                    showSeekBar = true,
                                    showVolumeSlider = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isAppDrawerOpen,
                            enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)),
                            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            AppDrawerOverlay(
                                apps = uiState.filteredDrivingApps,
                                totalRegisteredCount = uiState.registeredDrivingApps.size,
                                pinnedPackageNames = uiState.pinnedPackageNames,
                                searchQuery = uiState.appSearchQuery,
                                isLoading = uiState.isLoadingApps,
                                onSearchQueryChange = onSearchQueryChange,
                                onLaunchApp = onLaunchApp,
                                onTogglePin = onTogglePinApp,
                                onManageDrivingApps = onOpenDrivingAppsPicker,
                                onClose = onCloseAppDrawer
                            )
                        }
                    }

                    CompactBottomQuickDock(
                        pinnedApps = uiState.pinnedApps,
                        isHomeActive = !uiState.isAppDrawerOpen && !uiState.isSettingsOpen,
                        isAppDrawerOpen = uiState.isAppDrawerOpen,
                        isSettingsOpen = uiState.isSettingsOpen,
                        onHomeClick = onHomeClick,
                        onAppDrawerClick = {
                            if (uiState.isAppDrawerOpen) onCloseAppDrawer() else onAppDrawerClick()
                        },
                        onLaunchApp = onLaunchApp,
                        onSettingsClick = {
                            if (uiState.isSettingsOpen) onCloseSettings() else onSettingsClick()
                        }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.isSettingsOpen,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)),
            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            SettingsOverlay(
                settingsPage = uiState.settingsPage,
                allApps = uiState.filteredAllAppsForSettings,
                registeredDrivingPackages = uiState.registeredDrivingPackages,
                preferredMusicPackage = uiState.preferredMusicPackage,
                preferredMusicAppName = uiState.preferredMusicApp?.label,
                searchQuery = uiState.settingsSearchQuery,
                hasLocationPermission = uiState.telemetry.hasLocationPermission,
                hasNotificationAccess = uiState.media.hasNotificationAccess,
                onSearchQueryChange = onSettingsSearchQueryChange,
                onOpenDrivingAppsPicker = onOpenDrivingAppsPicker,
                onOpenMusicAppPicker = onOpenMusicAppPicker,
                onToggleRegisteredDrivingApp = onToggleRegisteredDrivingApp,
                onSelectPreferredMusicApp = onSelectPreferredMusicApp,
                onOpenHomeSettings = onOpenHomeSettings,
                onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                onRequestLocationPermission = onRequestLocationPermission,
                onResetMaxSpeed = onResetMaxSpeed,
                onBack = onNavigateSettingsBack,
                onDismiss = onCloseSettings
            )
        }
    }
}
