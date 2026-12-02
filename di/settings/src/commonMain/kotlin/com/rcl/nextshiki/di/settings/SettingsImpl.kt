package com.rcl.nextshiki.di.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

internal class SettingsImpl(private val store: DataStore<Preferences>) : ISettingsRepo {
    override suspend fun setValues(vararg values: Pair<String, String?>) {
        store.edit { preferences ->
            for ((name, value) in values) {
                val key = stringPreferencesKey(name)
                if (value == null) preferences.remove(key) else preferences[key] = value
            }
        }
    }

    override suspend fun getValue(key: String): String? =
        store.data.first()[stringPreferencesKey(key)]
}
