package com.rcl.nextshiki.di.settings

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.util.prefs.Preferences as JavaPreferences
import okio.Path.Companion.toPath

internal actual fun createSettingsStore(): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(migrations = listOf(DesktopSettingsMigration)) {
        val directory = Path.of(System.getProperty("user.home"), ".nextshiki")
        if ("posix" in FileSystems.getDefault().supportedFileAttributeViews()) {
            val ownerOnly = PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------"))
            Files.createDirectories(directory, ownerOnly)
        } else {
            Files.createDirectories(directory)
        }
        directory.resolve(SETTINGS_FILE).toString().toPath()
    }

private object DesktopSettingsMigration : DataMigration<Preferences> {
    private val migratedKey = booleanPreferencesKey("java_preferences_migrated")

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        currentData[migratedKey] != true

    override suspend fun migrate(currentData: Preferences): Preferences {
        val legacy = JavaPreferences.userRoot()
        return currentData.toMutablePreferences().apply {
            if (legacy.get("refCode", null) != null || legacy.get("authCode", null) != null) {
                for (name in authSettingsKeys) {
                    val key = stringPreferencesKey(name)
                    if (this[key] == null) legacy.get(name, null)?.let { this[key] = it }
                }
            }
            this[migratedKey] = true
        }.toPreferences()
    }

    // The old application used the shared user root. Keep its keys and use the marker to import once.
    override suspend fun cleanUp() = Unit
}
