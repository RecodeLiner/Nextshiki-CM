package com.rcl.nextshiki.di.settings

interface ISettingsRepo {
    suspend fun setValues(vararg values: Pair<String, String?>)
    suspend fun getValue(key: String): String?
}

class SettingsStorageException internal constructor(cause: Exception) :
    Exception("Could not access encrypted Nextshiki settings", cause)
