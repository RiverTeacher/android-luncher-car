package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.driveDeckDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "drivedeck_preferences"
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val PINNED_PACKAGES = stringPreferencesKey("pinned_dock_packages")
        val DARK_MAP_STYLE = booleanPreferencesKey("dark_map_style")
    }

    val pinnedPackages: Flow<List<String>> = context.driveDeckDataStore.data.map { prefs ->
        prefs[Keys.PINNED_PACKAGES]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.take(MAX_PINNED_APPS)
            ?: emptyList()
    }

    val isDarkMapStyle: Flow<Boolean> = context.driveDeckDataStore.data.map { prefs ->
        prefs[Keys.DARK_MAP_STYLE] ?: true
    }

    suspend fun togglePinnedPackage(packageName: String) {
        context.driveDeckDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableList()
                ?: mutableListOf()

            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                if (current.size >= MAX_PINNED_APPS) {
                    current.removeAt(0)
                }
                current.add(packageName)
            }
            prefs[Keys.PINNED_PACKAGES] = current.joinToString(",")
        }
    }

    suspend fun setDarkMapStyle(isDark: Boolean) {
        context.driveDeckDataStore.edit { prefs ->
            prefs[Keys.DARK_MAP_STYLE] = isDark
        }
    }

    companion object {
        const val MAX_PINNED_APPS = 4
    }
}
