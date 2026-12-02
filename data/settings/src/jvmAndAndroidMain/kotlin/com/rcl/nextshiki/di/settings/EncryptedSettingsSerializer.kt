package com.rcl.nextshiki.di.settings

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import java.io.DataInputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

internal const val SETTINGS_FILE = "nextshiki.settings.enc"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val NONCE_SIZE = 12
private const val TAG_BITS = 128
private val formatHeader = byteArrayOf('N'.code.toByte(), 'S'.code.toByte(), 1)

internal class EncryptedSettingsSerializer(
    private val loadKey: (allowCreation: Boolean) -> SecretKey,
) : Serializer<StoredSettings> {
    override val defaultValue = StoredSettings()
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun readFrom(input: InputStream): StoredSettings {
        val source = DataInputStream(input)
        val header = ByteArray(formatHeader.size)
        val nonce = ByteArray(NONCE_SIZE)
        try {
            source.readFully(header)
            source.readFully(nonce)
        } catch (error: EOFException) {
            throw CorruptionException("Incomplete Nextshiki settings header", error)
        }
        if (!header.contentEquals(formatHeader)) {
            throw CorruptionException("Invalid Nextshiki settings header")
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, loadKey(false), GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(header)
        val jsonBytes = cipher.doFinal(input.readBytes())
        return try {
            json.decodeFromString(jsonBytes.decodeToString())
        } catch (error: SerializationException) {
            throw CorruptionException("Invalid Nextshiki settings JSON", error)
        } finally {
            jsonBytes.fill(0)
        }
    }

    override suspend fun writeTo(t: StoredSettings, output: OutputStream) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, loadKey(true))
        val nonce = cipher.iv
        check(nonce.size == NONCE_SIZE)
        cipher.updateAAD(formatHeader)
        val jsonBytes = json.encodeToString(t).encodeToByteArray()
        try {
            output.write(formatHeader)
            output.write(nonce)
            output.write(cipher.doFinal(jsonBytes))
        } finally {
            jsonBytes.fill(0)
        }
    }
}
