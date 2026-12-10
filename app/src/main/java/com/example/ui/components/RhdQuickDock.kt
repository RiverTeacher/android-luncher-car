package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.apps.LauncherAppItem

/**
 * Right-Hand Drive (RHD) vertical cockpit quick dock positioned along the far-right screen edge
 * for effortless reach from the driver's seat.
 */
@Composable
fun RhdVerticalQuickDock(
    pinnedApps: List<LauncherAppItem>,
    isHomeActive: Boolean,
    isAppDrawerOpen: Boolean,
    isSettingsOpen: Boolean,
    onHomeClick: () -> Unit,
    onAppDrawerClick: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CockpitPanel(
        modifier = modifier
            .width(80.dp)
            .fillMaxHeight()
            .testTag("rhd_vertical_quick_dock"),
        cornerRadius = 24.dp,
        borderColor = MaterialTheme.colorScheme.outline
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top primary navigation (Home & App Drawer)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DockActionButton(
                    icon = Icons.Rounded.Home,
                    contentDescription = stringResource(R.string.dock_home),
                    selected = isHomeActive,
                    onClick = onHomeClick,
                    testTag = "dock_home_button"
                )
                DockActionButton(
                    icon = Icons.Rounded.Apps,
                    contentDescription = stringResource(R.string.dock_apps),
                    selected = isAppDrawerOpen,
                    onClick = onAppDrawerClick,
                    testTag = "dock_apps_button"
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 8.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            )

            // Pinned quick-launch apps (up to 4)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                pinnedApps.take(4).forEach { app ->
                    DockPinnedAppButton(
                        app = app,
                        onClick = { onLaunchApp(app.packageName) }
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 8.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            )

            // Bottom cockpit settings button
            DockActionButton(
                icon = Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.dock_settings),
                selected = isSettingsOpen,
                onClick = onSettingsClick,
                testTag = "dock_settings_button"
            )
        }
    }
}

/**
 * Adaptive bottom dock for portrait/compact viewports, respecting navigationBars window insets
 * and keeping primary Home/Apps buttons positioned on the right for RHD ergonomics.
 */
@Composable
fun CompactBottomQuickDock(
    pinnedApps: List<LauncherAppItem>,
    isHomeActive: Boolean,
    isAppDrawerOpen: Boolean,
    isSettingsOpen: Boolean,
    onHomeClick: () -> Unit,
    onAppDrawerClick: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CockpitPanel(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("compact_bottom_quick_dock"),
        cornerRadius = 22.dp,
        borderColor = MaterialTheme.colorScheme.outline
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DockActionButton(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.dock_settings),
                selected = isSettingsOpen,
                onClick = onSettingsClick,
                testTag = "dock_settings_button"
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                pinnedApps.take(3).forEach { app ->
                    DockPinnedAppButton(
                        app = app,
                        onClick = { onLaunchApp(app.packageName) }
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockActionButton(
                    icon = Icons.Rounded.Apps,
                    contentDescription = stringResource(R.string.dock_apps),
                    selected = isAppDrawerOpen,
                    onClick = onAppDrawerClick,
                    testTag = "dock_apps_button"
                )
                DockActionButton(
                    icon = Icons.Rounded.Home,
                    contentDescription = stringResource(R.string.dock_home),
                    selected = isHomeActive,
                    onClick = onHomeClick,
                    testTag = "dock_home_button"
                )
            }
        }
    }
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.Transparent
    }
    val iconColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
private fun DockPinnedAppButton(
    app: LauncherAppItem,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.4f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(6.dp)
            .testTag("dock_app_${app.packageName}"),
        contentAlignment = Alignment.Center
    ) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = app.label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
