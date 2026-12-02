package com.rcl.nextshiki.di.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

object SettingsModuleObject {
    val settingsImpl: ISettingsRepo by lazy { SettingsImpl(createSettingsStore()) }
}

internal const val SETTINGS_FILE = "nextshiki.preferences_pb"
internal val authSettingsKeys = setOf("authCode", "refCode", "id")

internal expect fun createSettingsStore(): DataStore<Preferences>
