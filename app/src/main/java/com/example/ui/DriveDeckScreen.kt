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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.ui.components.AppDrawerOverlay
import com.example.ui.components.ClockWeatherRow
import com.example.ui.components.CockpitMapPanel
import com.example.ui.components.CompactBottomQuickDock
import com.example.ui.components.MediaControlCard
import com.example.ui.components.RhdVerticalQuickDock
import com.example.ui.components.SettingsOverlay
import com.example.ui.components.SpeedometerCard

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
    onSetMapFollow: (Boolean) -> Unit,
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

    val backgroundBrush = Brush.radialGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.background
        ),
        radius = 1200f
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(backgroundBrush)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideCockpit = maxWidth >= 640.dp
            val isCompactHeight = maxHeight < 500.dp

            if (isWideCockpit) {
                val outerPadH = if (isCompactHeight) 10.dp else 14.dp
                val outerPadV = if (isCompactHeight) 8.dp else 12.dp
                val colSpacing = if (isCompactHeight) 10.dp else 14.dp
                val cardSpacing = if (isCompactHeight) 8.dp else 12.dp

                // Tablet / Phone Landscape Cockpit Layout (Right-Hand Drive Ergonomics)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = outerPadH, vertical = outerPadV),
                    horizontalArrangement = Arrangement.spacedBy(colSpacing)
                ) {
                    // Main Content Workspace (Map + Right Dashboard Column, or App Drawer Overlay)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(colSpacing)
                        ) {
                            // Hero Map Panel (Left, Standard White OSM)
                            CockpitMapPanel(
                                telemetry = uiState.telemetry,
                                isFollowEnabled = uiState.isMapFollowEnabled,
                                recenterToken = uiState.mapRecenterToken,
                                isFullscreen = uiState.isMapFullscreen,
                                onSetFollowEnabled = onSetMapFollow,
                                onToggleFullscreen = onToggleMapFullscreen,
                                onRequestLocationPermission = onRequestLocationPermission,
                                modifier = Modifier
                                    .weight(if (uiState.isMapFullscreen) 1f else 0.54f)
                                    .fillMaxHeight()
                            )

                            // Driver-Side Dashboard Column (Clock+Weather, Responsive Speedometer, Media)
                            if (!uiState.isMapFullscreen) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.46f)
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
                                        preferredMusicAppName = uiState.preferredMusicApp?.label,
                                        onOpenMusicApp = onMediaAppTap,
                                        onPrevious = onMediaPrevious,
                                        onPlayPause = onMediaPlayPause,
                                        onNext = onMediaNext,
                                        onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                                        compact = isCompactHeight,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Slide-in Curated Driving App Drawer Overlay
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

                    // Far-Right RHD Quick Dock (responsive height + scrollable pinned apps)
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
                // Compact / Portrait Adaptive Layout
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
                                recenterToken = uiState.mapRecenterToken,
                                isFullscreen = uiState.isMapFullscreen,
                                onSetFollowEnabled = onSetMapFollow,
                                onToggleFullscreen = onToggleMapFullscreen,
                                onRequestLocationPermission = onRequestLocationPermission,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (uiState.isMapFullscreen) 500.dp else 270.dp)
                            )

                            if (!uiState.isMapFullscreen) {
                                SpeedometerCard(
                                    telemetry = uiState.telemetry,
                                    onResetMaxSpeed = onResetMaxSpeed,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                )

                                MediaControlCard(
                                    media = uiState.media,
                                    preferredMusicAppName = uiState.preferredMusicApp?.label,
                                    onOpenMusicApp = onMediaAppTap,
                                    onPrevious = onMediaPrevious,
                                    onPlayPause = onMediaPlayPause,
                                    onNext = onMediaNext,
                                    onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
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

        // Settings & App/Music Pickers Modal Overlay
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
