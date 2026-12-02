package com.rcl.nextshiki.di.settings

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.rcl.nextshiki.di.settingskey.loadSettingsKey
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.util.prefs.Preferences
import kotlinx.coroutines.CoroutineScope

fun createSettingsRepository(scope: CoroutineScope): ISettingsRepo = SettingsImpl(createSettingsStore(scope))

private fun createSettingsStore(scope: CoroutineScope): DataStore<StoredSettings> {
    val directory = Path.of(System.getProperty("user.home"), ".nextshiki")
    val migration = LegacySettingsMigration(
        preferencesFile = directory.resolve(LEGACY_SETTINGS_FILE).toFile(),
        readOlderValues = ::readJavaPreferences,
    )
    return DataStoreFactory.create(
        serializer = EncryptedSettingsSerializer(::loadSettingsKey),
        migrations = listOf(migration),
        scope = scope,
        produceFile = {
            if ("posix" in FileSystems.getDefault().supportedFileAttributeViews()) {
                val ownerOnly = PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------"))
                Files.createDirectories(directory, ownerOnly)
            } else {
                Files.createDirectories(directory)
            }
            directory.resolve(SETTINGS_FILE).toFile()
        },
    )
}

private fun readJavaPreferences(): Map<String, String> {
    // Older versions used the shared user root. Leave its entries in place.
    val legacy = Preferences.userRoot()
    if (legacy.get("refCode", null) == null && legacy.get("authCode", null) == null) return emptyMap()
    return authSettingsKeys.mapNotNull { key -> legacy.get(key, null)?.let { key to it } }.toMap()
}
