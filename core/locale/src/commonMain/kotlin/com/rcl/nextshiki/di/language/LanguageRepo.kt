package com.rcl.nextshiki.di.language

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class LanguageRepo {
    private val locale = MutableStateFlow(supportedLanguage(getCurrentLanguage()))
    val localeVar = locale.asStateFlow()

    fun getCurrentCode(): String = locale.value

    fun refreshSystemLanguage(language: String = getCurrentLanguage()) {
        locale.value = supportedLanguage(language)
    }

    private fun supportedLanguage(language: String): String =
        if (language.equals("ru", ignoreCase = true)) "ru" else "en"
}
