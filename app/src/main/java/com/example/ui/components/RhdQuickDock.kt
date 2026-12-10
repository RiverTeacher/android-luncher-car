package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.apps.LauncherAppItem

/**
 * Right-Hand Drive (RHD) vertical cockpit quick dock positioned along the far-right screen edge.
 * Adapts button dimensions to available height and scrolls pinned apps gracefully so every
 * registered app remains reachable even on compact landscape smartphones.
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
    BoxWithConstraints(modifier = modifier.fillMaxHeight()) {
        val compact = maxHeight < 460.dp
        val dockWidth = if (compact) 70.dp else 80.dp
        val buttonSize = if (compact) 48.dp else 56.dp
        val spacing = if (compact) 6.dp else 10.dp
        val outerPadV = if (compact) 8.dp else 12.dp

        CockpitPanel(
            modifier = Modifier
                .width(dockWidth)
                .fillMaxHeight()
                .testTag("rhd_vertical_quick_dock"),
            cornerRadius = if (compact) 20.dp else 24.dp,
            borderColor = MaterialTheme.colorScheme.outline
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .padding(vertical = outerPadV, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                // Top fixed navigation (Home & App Drawer)
                DockActionButton(
                    icon = Icons.Rounded.Home,
                    contentDescription = stringResource(R.string.dock_home),
                    selected = isHomeActive,
                    buttonSize = buttonSize,
                    onClick = onHomeClick,
                    testTag = "dock_home_button"
                )
                DockActionButton(
                    icon = Icons.Rounded.Apps,
                    contentDescription = stringResource(R.string.dock_apps),
                    selected = isAppDrawerOpen,
                    buttonSize = buttonSize,
                    onClick = onAppDrawerClick,
                    testTag = "dock_apps_button"
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                )

                // Scrollable middle slot for pinned quick-launch apps so none are ever clipped
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("dock_pinned_apps_list"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterVertically),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(pinnedApps, key = { it.packageName }) { app ->
                        DockPinnedAppButton(
                            app = app,
                            buttonSize = buttonSize,
                            onClick = { onLaunchApp(app.packageName) }
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                )

                // Bottom fixed cockpit settings button
                DockActionButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.dock_settings),
                    selected = isSettingsOpen,
                    buttonSize = buttonSize,
                    onClick = onSettingsClick,
                    testTag = "dock_settings_button"
                )
            }
        }
    }
}

/**
 * Adaptive bottom dock for portrait/compact viewports, respecting navigationBars window insets
 * and allowing pinned apps to scroll horizontally so all pinned apps stay accessible.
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
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DockActionButton(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.dock_settings),
                selected = isSettingsOpen,
                buttonSize = 50.dp,
                onClick = onSettingsClick,
                testTag = "dock_settings_button"
            )

            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(pinnedApps, key = { it.packageName }) { app ->
                    DockPinnedAppButton(
                        app = app,
                        buttonSize = 50.dp,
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
                    buttonSize = 50.dp,
                    onClick = onAppDrawerClick,
                    testTag = "dock_apps_button"
                )
                DockActionButton(
                    icon = Icons.Rounded.Home,
                    contentDescription = stringResource(R.string.dock_home),
                    selected = isHomeActive,
                    buttonSize = 50.dp,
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
    buttonSize: Dp,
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
            .size(buttonSize)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier.size(if (buttonSize <= 48.dp) 24.dp else 28.dp)
        )
    }
}

@Composable
private fun DockPinnedAppButton(
    app: LauncherAppItem,
    buttonSize: Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(buttonSize)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.4f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(5.dp)
            .testTag("dock_app_${app.packageName}"),
        contentAlignment = Alignment.Center
    ) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier
                    .size(buttonSize - 12.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = app.label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
