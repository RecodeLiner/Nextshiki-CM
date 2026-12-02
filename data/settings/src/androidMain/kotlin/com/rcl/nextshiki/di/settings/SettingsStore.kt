package com.rcl.nextshiki.di.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.rcl.nextshiki.di.settingskey.loadSettingsKey
import java.io.File
import kotlinx.coroutines.CoroutineScope

fun createSettingsRepository(context: Context, scope: CoroutineScope): ISettingsRepo =
    SettingsImpl(createSettingsStore(context.applicationContext, scope))

private fun createSettingsStore(context: Context, scope: CoroutineScope): DataStore<StoredSettings> {
    val legacy = context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)
    val migration = LegacySettingsMigration(
        preferencesFile = File(context.filesDir, "datastore/$LEGACY_SETTINGS_FILE"),
        readOlderValues = {
            legacy.all.mapNotNull { (name, value) ->
                (value as? String)?.takeIf { name in authSettingsKeys }?.let { name to it }
            }.toMap()
        },
        cleanUpOlderValues = {
            val presentKeys = authSettingsKeys.filter(legacy::contains)
            if (presentKeys.isNotEmpty()) {
                val editor = legacy.edit()
                presentKeys.forEach { editor.remove(it) }
                check(editor.commit()) { "Could not remove migrated Android settings" }
            }
        },
    )
    return DataStoreFactory.create(
        serializer = EncryptedSettingsSerializer(::loadSettingsKey),
        migrations = listOf(migration),
        scope = scope,
        produceFile = { File(context.noBackupFilesDir, SETTINGS_FILE) },
    )
}
