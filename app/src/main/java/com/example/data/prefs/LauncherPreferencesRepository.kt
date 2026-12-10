package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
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
        val REGISTERED_DRIVING_APPS = stringPreferencesKey("registered_driving_apps")
        val PINNED_PACKAGES = stringPreferencesKey("pinned_dock_packages")
        val PREFERRED_MUSIC_PACKAGE = stringPreferencesKey("preferred_music_package")
    }

    val registeredDrivingPackages: Flow<List<String>> = context.driveDeckDataStore.data.map { prefs ->
        parsePackageList(prefs[Keys.REGISTERED_DRIVING_APPS])
    }

    val pinnedPackages: Flow<List<String>> = context.driveDeckDataStore.data.map { prefs ->
        parsePackageList(prefs[Keys.PINNED_PACKAGES]).take(MAX_PINNED_APPS)
    }

    val preferredMusicPackage: Flow<String?> = context.driveDeckDataStore.data.map { prefs ->
        prefs[Keys.PREFERRED_MUSIC_PACKAGE]?.takeIf { it.isNotBlank() }
    }

    suspend fun toggleRegisteredDrivingApp(packageName: String) {
        context.driveDeckDataStore.edit { prefs ->
            val current = parsePackageList(prefs[Keys.REGISTERED_DRIVING_APPS]).toMutableList()
            if (current.contains(packageName)) {
                current.remove(packageName)
                // Also remove from pinned dock apps to stay consistent with curated driving list
                val pinned = parsePackageList(prefs[Keys.PINNED_PACKAGES]).toMutableList()
                if (pinned.remove(packageName)) {
                    prefs[Keys.PINNED_PACKAGES] = pinned.joinToString(",")
                }
            } else {
                current.add(packageName)
            }
            prefs[Keys.REGISTERED_DRIVING_APPS] = current.joinToString(",")
        }
    }

    suspend fun togglePinnedPackage(packageName: String) {
        context.driveDeckDataStore.edit { prefs ->
            val current = parsePackageList(prefs[Keys.PINNED_PACKAGES]).toMutableList()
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

    suspend fun setPreferredMusicPackage(packageName: String?) {
        context.driveDeckDataStore.edit { prefs ->
            if (packageName.isNullOrBlank()) {
                prefs.remove(Keys.PREFERRED_MUSIC_PACKAGE)
            } else {
                prefs[Keys.PREFERRED_MUSIC_PACKAGE] = packageName.trim()
            }
        }
    }

    private fun parsePackageList(raw: String?): List<String> =
        raw?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?: emptyList()

    companion object {
        const val MAX_PINNED_APPS = 4
    }
}
