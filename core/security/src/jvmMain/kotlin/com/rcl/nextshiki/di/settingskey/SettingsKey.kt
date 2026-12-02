package com.rcl.nextshiki.di.settingskey

import com.github.javakeyring.Keyring
import com.github.javakeyring.PasswordAccessException
import java.io.IOException
import java.util.Base64
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

private const val KEY_SERVICE = "com.rcl.nextshiki"
private const val KEY_ACCOUNT = "settings-aes-v1"

fun loadSettingsKey(allowCreation: Boolean): SecretKey = try {
    Keyring.create().use { keyring ->
        val encoded = try {
            keyring.getPassword(KEY_SERVICE, KEY_ACCOUNT)
        } catch (error: PasswordAccessException) {
            if (!allowCreation) throw error
            null
        }
        if (encoded != null) {
            SecretKeySpec(Base64.getDecoder().decode(encoded), "AES")
        } else {
            check(allowCreation) { "Nextshiki settings key is missing from the system keyring" }
            val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
            keyring.setPassword(KEY_SERVICE, KEY_ACCOUNT, Base64.getEncoder().encodeToString(key.encoded))
            key
        }
    }
} catch (error: LinkageError) {
    throw IOException("Could not load the native system keyring", error)
}
