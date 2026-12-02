package com.rcl.nextshiki.di.settings

import kotlinx.serialization.Serializable

@Serializable
internal data class StoredSettings(
    val values: Map<String, String> = emptyMap(),
    val legacyImported: Boolean = false,
)
