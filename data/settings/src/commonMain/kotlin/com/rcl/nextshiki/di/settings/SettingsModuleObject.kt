package com.rcl.nextshiki.di.settings

import androidx.datastore.core.DataStore

object SettingsModuleObject {
    val settingsImpl: ISettingsRepo by lazy { SettingsImpl(createSettingsStore()) }
}

internal expect fun createSettingsStore(): DataStore<StoredSettings>
