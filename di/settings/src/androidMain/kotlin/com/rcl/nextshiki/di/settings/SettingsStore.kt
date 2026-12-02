package com.rcl.nextshiki.di.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File

private lateinit var applicationContext: Context

fun initializeSettings(context: Context) {
    applicationContext = context.applicationContext
}

internal actual fun createSettingsStore(): DataStore<Preferences> {
    val context = applicationContext
    return PreferenceDataStoreFactory.create(
        migrations = listOf(SharedPreferencesMigration(
            context = context,
            sharedPreferencesName = "${context.packageName}_preferences",
            keysToMigrate = authSettingsKeys,
        )),
        produceFile = { File(context.filesDir, "datastore/$SETTINGS_FILE") },
    )
}
