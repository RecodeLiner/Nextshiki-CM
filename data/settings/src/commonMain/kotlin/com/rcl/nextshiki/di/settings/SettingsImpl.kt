package com.rcl.nextshiki.di.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

internal class SettingsImpl(private val store: DataStore<StoredSettings>) : ISettingsRepo {
    override suspend fun setValues(vararg values: Pair<String, String?>): Unit = accessStore {
        store.updateData { settings ->
            val updated = settings.values.toMutableMap()
            for ((name, value) in values) {
                if (value == null) updated.remove(name) else updated[name] = value
            }
            if (updated == settings.values) settings else settings.copy(values = updated, legacyImported = true)
        }
    }

    override suspend fun getValue(key: String): String? = accessStore { store.data.first().values[key] }

    private suspend inline fun <T> accessStore(block: () -> T): T = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        throw SettingsStorageException(error)
    }
}
