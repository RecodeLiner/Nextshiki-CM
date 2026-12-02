package com.rcl.nextshiki.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.rcl.nextshiki.di.language.LanguageRepo
import dev.icerock.moko.resources.StringResource
import dev.icerock.moko.resources.compose.stringResource as mokoStringResource
import dev.icerock.moko.resources.desc.StringDesc

private val LocalAppLanguage = compositionLocalOf { "en" }

@Composable
internal fun LocalizedContent(lang: LanguageRepo, content: @Composable () -> Unit) {
    val language by lang.localeVar.collectAsState()
    StringDesc.localeType = StringDesc.LocaleType.Custom(language)
    CompositionLocalProvider(LocalAppLanguage provides language, content = content)
}

@Composable
internal fun stringResource(resource: StringResource): String =
    key(LocalAppLanguage.current) { mokoStringResource(resource) }

@Composable
internal fun stringResource(resource: StringResource, vararg args: Any): String =
    key(LocalAppLanguage.current) { mokoStringResource(resource, *args) }

fun getLangRes(currentCode: String, russian: String, english: String) : String {
    //This function only for work with moko
    return if (currentCode == "ru") russian else english
}