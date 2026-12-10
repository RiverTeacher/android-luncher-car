package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.apps.LauncherAppItem
import com.example.ui.SettingsPage

@Composable
fun SettingsOverlay(
    settingsPage: SettingsPage,
    allApps: List<LauncherAppItem>,
    registeredDrivingPackages: List<String>,
    preferredMusicPackage: String?,
    preferredMusicAppName: String?,
    searchQuery: String,
    hasLocationPermission: Boolean,
    hasNotificationAccess: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onOpenDrivingAppsPicker: () -> Unit,
    onOpenMusicAppPicker: () -> Unit,
    onToggleRegisteredDrivingApp: (String) -> Unit,
    onSelectPreferredMusicApp: (String?) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onResetMaxSpeed: () -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) {
        onBack()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        val isPicker = settingsPage != SettingsPage.MAIN
        CockpitPanel(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth(0.92f)
                .then(if (isPicker) Modifier.fillMaxHeight(0.90f) else Modifier)
                .clickable(enabled = false, onClick = {})
                .testTag("settings_dialog"),
            cornerRadius = 24.dp,
            accentGlow = MaterialTheme.colorScheme.primary
        ) {
            when (settingsPage) {
                SettingsPage.MAIN -> SettingsMainContent(
                    registeredCount = registeredDrivingPackages.size,
                    preferredMusicAppName = preferredMusicAppName,
                    hasLocationPermission = hasLocationPermission,
                    hasNotificationAccess = hasNotificationAccess,
                    onOpenDrivingAppsPicker = onOpenDrivingAppsPicker,
                    onOpenMusicAppPicker = onOpenMusicAppPicker,
                    onOpenHomeSettings = onOpenHomeSettings,
                    onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                    onRequestLocationPermission = onRequestLocationPermission,
                    onResetMaxSpeed = {
                        onResetMaxSpeed()
                        onDismiss()
                    },
                    onDismiss = onDismiss
                )

                SettingsPage.DRIVING_APPS_PICKER -> DrivingAppsPickerContent(
                    apps = allApps,
                    registeredDrivingPackages = registeredDrivingPackages,
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    onToggleApp = onToggleRegisteredDrivingApp,
                    onBack = onBack,
                    onDone = onDismiss
                )

                SettingsPage.MUSIC_APP_PICKER -> MusicAppPickerContent(
                    apps = allApps,
                    selectedPackage = preferredMusicPackage,
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    onSelectApp = onSelectPreferredMusicApp,
                    onBack = onBack,
                    onDone = onDismiss
                )
            }
        }
    }
}

@Composable
private fun SettingsMainContent(
    registeredCount: Int,
    preferredMusicAppName: String?,
    hasLocationPermission: Boolean,
    hasNotificationAccess: Boolean,
    onOpenDrivingAppsPicker: () -> Unit,
    onOpenMusicAppPicker: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onResetMaxSpeed: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            FilledTonalIconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("settings_close_button"),
                shape = CircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.settings_close)
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        // Curated Driving Apps Management
        SettingsActionRow(
            icon = Icons.Rounded.Apps,
            iconTint = MaterialTheme.colorScheme.primary,
            title = stringResource(R.string.settings_driving_apps_title),
            subtitle = if (registeredCount > 0) {
                stringResource(R.string.settings_driving_apps_desc_count, registeredCount)
            } else {
                stringResource(R.string.settings_driving_apps_desc_empty)
            },
            actionLabel = stringResource(R.string.settings_select_action),
            emphasize = registeredCount == 0,
            onClick = onOpenDrivingAppsPicker,
            testTag = "settings_driving_apps_button"
        )

        // Preferred Music App Selection
        SettingsActionRow(
            icon = Icons.Rounded.LibraryMusic,
            iconTint = MaterialTheme.colorScheme.primary,
            title = stringResource(R.string.settings_music_app_title),
            subtitle = if (!preferredMusicAppName.isNullOrBlank()) {
                stringResource(R.string.settings_music_app_desc_set, preferredMusicAppName)
            } else {
                stringResource(R.string.settings_music_app_desc_unset)
            },
            actionLabel = stringResource(R.string.settings_select_action),
            emphasize = false,
            onClick = onOpenMusicAppPicker,
            testTag = "settings_music_app_button"
        )

        // Default Home Launcher Setup
        SettingsActionRow(
            icon = Icons.Rounded.Home,
            iconTint = MaterialTheme.colorScheme.primary,
            title = stringResource(R.string.settings_home_launcher_title),
            subtitle = stringResource(R.string.settings_home_launcher_desc),
            actionLabel = stringResource(R.string.settings_open_action),
            emphasize = false,
            onClick = onOpenHomeSettings,
            testTag = "settings_home_launcher_button"
        )

        // Notification Access for Media Metadata
        SettingsActionRow(
            icon = Icons.Rounded.NotificationsActive,
            iconTint = if (hasNotificationAccess) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.secondary
            },
            title = stringResource(R.string.settings_notification_access_title),
            subtitle = stringResource(
                if (hasNotificationAccess) {
                    R.string.settings_notification_access_granted
                } else {
                    R.string.settings_notification_access_needed
                }
            ),
            actionLabel = stringResource(R.string.settings_open_action),
            emphasize = !hasNotificationAccess,
            onClick = onOpenNotificationAccessSettings,
            testTag = "settings_notification_access_button"
        )

        // Location Permission
        SettingsActionRow(
            icon = Icons.Rounded.LocationOn,
            iconTint = if (hasLocationPermission) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.error
            },
            title = stringResource(R.string.settings_location_title),
            subtitle = stringResource(
                if (hasLocationPermission) {
                    R.string.settings_location_granted
                } else {
                    R.string.settings_location_needed
                }
            ),
            actionLabel = stringResource(
                if (hasLocationPermission) R.string.settings_open_action else R.string.settings_grant_action
            ),
            emphasize = !hasLocationPermission,
            onClick = onRequestLocationPermission,
            testTag = "settings_location_button"
        )

        // Reset Peak Speed
        SettingsActionRow(
            icon = Icons.Rounded.Speed,
            iconTint = MaterialTheme.colorScheme.secondary,
            title = stringResource(R.string.settings_reset_max_speed),
            subtitle = stringResource(R.string.speed_reset_max),
            actionLabel = stringResource(R.string.settings_reset_action),
            emphasize = false,
            onClick = onResetMaxSpeed,
            testTag = "settings_reset_speed_button"
        )
    }
}

@Composable
private fun DrivingAppsPickerContent(
    apps: List<LauncherAppItem>,
    registeredDrivingPackages: List<String>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onToggleApp: (String) -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val selectedSet = registeredDrivingPackages.toSet()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PickerHeader(
            title = stringResource(R.string.settings_driving_apps_picker_title),
            subtitle = stringResource(R.string.settings_driving_apps_picker_hint),
            badgeCount = selectedSet.size,
            onBack = onBack,
            onDone = onDone
        )

        PickerSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("driving_apps_picker_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(apps, key = { it.packageName }) { app ->
                val checked = app.packageName in selectedSet
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (checked) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (checked) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onToggleApp(app.packageName) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("picker_driving_app_${app.packageName}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppSmallIcon(app = app)
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleApp(app.packageName) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = MaterialTheme.colorScheme.primary,
                            checkmarkColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun MusicAppPickerContent(
    apps: List<LauncherAppItem>,
    selectedPackage: String?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectApp: (String?) -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PickerHeader(
            title = stringResource(R.string.settings_music_app_picker_title),
            subtitle = stringResource(R.string.settings_music_app_picker_hint),
            badgeCount = null,
            onBack = onBack,
            onDone = onDone
        )

        PickerSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("music_app_picker_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            // Option to clear designated music app (fall back to currently playing app)
            item(key = "__clear_music_app__") {
                val isNoneSelected = selectedPackage == null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isNoneSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isNoneSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectApp(null) }
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .testTag("picker_music_app_none"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = stringResource(R.string.settings_music_app_clear),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (isNoneSelected) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.RadioButtonUnchecked
                        },
                        contentDescription = null,
                        tint = if (isNoneSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            items(apps, key = { it.packageName }) { app ->
                val isSelected = selectedPackage == app.packageName
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectApp(app.packageName) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("picker_music_app_${app.packageName}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppSmallIcon(app = app)
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (isSelected) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.RadioButtonUnchecked
                        },
                        contentDescription = null,
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerHeader(
    title: String,
    subtitle: String,
    badgeCount: Int?,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FilledTonalIconButton(
            onClick = onBack,
            modifier = Modifier
                .size(44.dp)
                .testTag("settings_back_button"),
            shape = CircleShape,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.settings_back)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (badgeCount != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "$badgeCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Button(
            onClick = onDone,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier.testTag("settings_done_button")
        ) {
            Text(text = stringResource(R.string.settings_done))
        }
    }
}

@Composable
private fun PickerSearchBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_picker_search"),
        placeholder = {
            Text(
                text = stringResource(R.string.apps_search_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.apps_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
}

@Composable
private fun AppSmallIcon(app: LauncherAppItem) {
    if (app.icon != null) {
        Image(
            bitmap = app.icon,
            contentDescription = app.label,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = app.label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    actionLabel: String,
    emphasize: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (emphasize) {
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag(testTag)
            ) {
                Text(text = actionLabel)
            }
        } else {
            FilledTonalButton(
                onClick = onClick,
                modifier = Modifier.testTag(testTag)
            ) {
                Text(text = actionLabel)
            }
        }
    }
}
