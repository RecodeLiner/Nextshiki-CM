package com.rcl.nextshiki.di.settings

import androidx.datastore.core.DataStoreFactory
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.HexFormat
import java.util.concurrent.atomic.AtomicBoolean
import javax.crypto.AEADBadTagException
import javax.crypto.KeyGenerator
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking

class EncryptedSettingsTest {
    @Test
    fun encryptsJsonWithFreshNonceAndRejectsTampering() = runBlocking<Unit> {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val serializer = EncryptedSettingsSerializer { key }
        val value = StoredSettings(mapOf("refCode" to "refresh-token-fixture"))
        suspend fun encode() = ByteArrayOutputStream().also { serializer.writeTo(value, it) }.toByteArray()

        val first = encode()
        val second = encode()
        assertFalse(first.contentEquals(second))
        assertFalse(first.decodeToString().contains("refresh-token-fixture"))
        assertEquals(value, serializer.readFrom(first.inputStream()))
        first[first.lastIndex] = (first.last().toInt() xor 1).toByte()
        assertFailsWith<AEADBadTagException> { serializer.readFrom(first.inputStream()) }
    }

    @Test
    fun deletingAnUnsavedSessionDoesNotRequireTheKeyring() = runBlocking {
        val directory = createTempDirectory("nextshiki-settings").toFile()
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val file = directory.resolve(SETTINGS_FILE)
            val store = DataStoreFactory.create(
                serializer = EncryptedSettingsSerializer { throw IOException("Keyring unavailable") },
                scope = scope,
                produceFile = { file },
            )
            SettingsImpl(store).setValues("authCode" to null, "refCode" to null, "id" to null)
            assertFalse(file.exists())
        } finally {
            scope.coroutineContext[Job]!!.cancelAndJoin()
            directory.deleteRecursively()
        }
    }

    @Test
    fun legacyFileSurvivesFailedWriteAndIsRemovedAfterSuccessfulImport() = runBlocking {
        val directory = createTempDirectory("nextshiki-settings").toFile()
        var scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val preferences = directory.resolve(LEGACY_SETTINGS_FILE)
            // AndroidX PreferenceMap containing refCode (string #5) and java_preferences_migrated (bool #1).
            val oldBytes = HexFormat.of().parseHex(
                "0a140a07726566436f646512092a0772656672657368" +
                    "0a1f0a196a6176615f707265666572656e6365735f6d6967726174656412020801",
            )
            preferences.writeBytes(oldBytes)
            val encryptedFile = directory.resolve(SETTINGS_FILE)
            val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
            val keyringAvailable = AtomicBoolean(false)
            fun openSettings() = SettingsImpl(
                DataStoreFactory.create(
                    serializer = EncryptedSettingsSerializer {
                        if (!keyringAvailable.get()) throw IOException("Keyring unavailable")
                        key
                    },
                    migrations = listOf(LegacySettingsMigration(preferences, {
                        mapOf("refCode" to "older-value", "authCode" to "older-code")
                    })),
                    scope = scope,
                    produceFile = { encryptedFile },
                ),
            )

            val settings = openSettings()
            assertFailsWith<SettingsStorageException> { settings.getValue("refCode") }
            assertContentEquals(oldBytes, preferences.readBytes())
            assertFalse(encryptedFile.exists())

            keyringAvailable.set(true)
            assertEquals("refresh", settings.getValue("refCode"))
            assertNull(settings.getValue("authCode"))
            assertFalse(preferences.exists())
            assertTrue(encryptedFile.exists())
            settings.setValues("refCode" to null)
            assertNull(settings.getValue("refCode"))

            scope.coroutineContext[Job]!!.cancelAndJoin()
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            assertNull(openSettings().getValue("refCode"))
        } finally {
            scope.coroutineContext[Job]!!.cancelAndJoin()
            directory.deleteRecursively()
        }
    }
}
