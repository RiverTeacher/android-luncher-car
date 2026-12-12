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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.apps.LauncherAppItem
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassSpecularEdge
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverSecondary

/**
 * Floating frosted-glass RHD Quick Dock with luminous active indicator bar
 * and vertically scrollable pinned driving apps.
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
        val dockWidth = if (compact) 68.dp else 78.dp
        val buttonSize = if (compact) 48.dp else 54.dp
        val spacing = if (compact) 6.dp else 10.dp
        val outerPadV = if (compact) 8.dp else 12.dp

        CockpitPanel(
            modifier = Modifier
                .width(dockWidth)
                .fillMaxHeight()
                .testTag("rhd_vertical_quick_dock"),
            cornerRadius = if (compact) 20.dp else 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .padding(vertical = outerPadV, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                GlassDockActionButton(
                    icon = Icons.Rounded.Home,
                    contentDescription = stringResource(R.string.dock_home),
                    selected = isHomeActive,
                    buttonSize = buttonSize,
                    isVerticalDock = true,
                    onClick = onHomeClick,
                    testTag = "dock_home_button"
                )
                GlassDockActionButton(
                    icon = Icons.Rounded.Apps,
                    contentDescription = stringResource(R.string.dock_apps),
                    selected = isAppDrawerOpen,
                    buttonSize = buttonSize,
                    isVerticalDock = true,
                    onClick = onAppDrawerClick,
                    testTag = "dock_apps_button"
                )

                GlassHairlineDivider(modifier = Modifier.padding(horizontal = 6.dp))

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
                        GlassDockPinnedAppButton(
                            app = app,
                            buttonSize = buttonSize,
                            onClick = { onLaunchApp(app.packageName) }
                        )
                    }
                }

                GlassHairlineDivider(modifier = Modifier.padding(horizontal = 6.dp))

                GlassDockActionButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.dock_settings),
                    selected = isSettingsOpen,
                    buttonSize = buttonSize,
                    isVerticalDock = true,
                    onClick = onSettingsClick,
                    testTag = "dock_settings_button"
                )
            }
        }
    }
}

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
        cornerRadius = 22.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassDockActionButton(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.dock_settings),
                selected = isSettingsOpen,
                buttonSize = 50.dp,
                isVerticalDock = false,
                onClick = onSettingsClick,
                testTag = "dock_settings_button"
            )

            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(pinnedApps, key = { it.packageName }) { app ->
                    GlassDockPinnedAppButton(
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
                GlassDockActionButton(
                    icon = Icons.Rounded.Apps,
                    contentDescription = stringResource(R.string.dock_apps),
                    selected = isAppDrawerOpen,
                    buttonSize = 50.dp,
                    isVerticalDock = false,
                    onClick = onAppDrawerClick,
                    testTag = "dock_apps_button"
                )
                GlassDockActionButton(
                    icon = Icons.Rounded.Home,
                    contentDescription = stringResource(R.string.dock_home),
                    selected = isHomeActive,
                    buttonSize = 50.dp,
                    isVerticalDock = false,
                    onClick = onHomeClick,
                    testTag = "dock_home_button"
                )
            }
        }
    }
}

@Composable
private fun GlassDockActionButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    buttonSize: Dp,
    isVerticalDock: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = Modifier
            .size(buttonSize)
            .clip(shape)
            .background(
                if (selected) {
                    Color.White.copy(alpha = 0.13f)
                } else {
                    Color.White.copy(alpha = 0.04f)
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) GlassSpecularEdge else Color.Transparent,
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) PureWhite else SilverSecondary,
            modifier = Modifier.size(if (buttonSize <= 48.dp) 23.dp else 26.dp)
        )

        // Luminous emerald/cyan micro-indicator bar on active state
        if (selected) {
            if (isVerticalDock) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 3.dp)
                        .width(3.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Brush.verticalGradient(listOf(CyanAccent, EmeraldAccent)))
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp)
                        .width(18.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Brush.horizontalGradient(listOf(CyanAccent, EmeraldAccent)))
                )
            }
        }
    }
}

@Composable
private fun GlassDockPinnedAppButton(
    app: LauncherAppItem,
    buttonSize: Dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = Modifier
            .size(buttonSize)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.75.dp, GlassBorderMid, shape)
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
                tint = PureWhite,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
