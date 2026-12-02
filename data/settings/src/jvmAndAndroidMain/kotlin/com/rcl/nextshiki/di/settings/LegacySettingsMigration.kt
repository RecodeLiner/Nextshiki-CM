package com.rcl.nextshiki.di.settings

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataMigration
import java.io.File
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoNumber

internal const val LEGACY_SETTINGS_FILE = "nextshiki.preferences_pb"
internal val authSettingsKeys = setOf("authCode", "refCode", "id")

// Retain the old readers for the transition release.
@OptIn(ExperimentalSerializationApi::class)
internal class LegacySettingsMigration(
    private val preferencesFile: File,
    private val readOlderValues: () -> Map<String, String>,
    private val cleanUpOlderValues: (() -> Unit)? = null,
) : DataMigration<StoredSettings> {
    override suspend fun shouldMigrate(currentData: StoredSettings): Boolean =
        preferencesFile.exists() ||
            ((!currentData.legacyImported || cleanUpOlderValues != null) && readOlderValues().isNotEmpty())

    override suspend fun migrate(currentData: StoredSettings): StoredSettings {
        if (currentData.legacyImported) return currentData
        // An existing Preferences DataStore is authoritative, even after sign-out.
        val imported = if (preferencesFile.exists()) readPreferencesFile() else readOlderValues()
        return currentData.copy(values = imported + currentData.values, legacyImported = true)
    }

    override suspend fun cleanUp() {
        cleanUpOlderValues?.invoke()
        check(!preferencesFile.exists() || preferencesFile.delete()) { "Could not remove the legacy settings file" }
    }

    private fun readPreferencesFile(): Map<String, String> {
        val data = try {
            ProtoBuf.decodeFromByteArray(PreferenceMap.serializer(), preferencesFile.readBytes())
        } catch (error: SerializationException) {
            throw CorruptionException("Invalid legacy Nextshiki preferences", error)
        }
        return data.preferences.mapNotNull { (key, value) ->
            value.text?.let { key to it }
        }.toMap()
    }

    // The other PreferenceDataStore value types are skipped by the decoder.
    @Serializable
    private data class PreferenceMap(@ProtoNumber(1) val preferences: Map<String, PreferenceValue> = emptyMap())

    @Serializable
    private data class PreferenceValue(@ProtoNumber(5) val text: String? = null)
}
