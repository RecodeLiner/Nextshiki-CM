package com.rcl.nextshiki.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.rcl.nextshiki.di.language.LanguageRepo
import com.rcl.nextshiki.domain.search.SearchType
import com.rcl.nextshiki.SharedRes
import com.rcl.nextshiki.search_anime
import com.rcl.nextshiki.search_manga
import com.rcl.nextshiki.search_ranobe
import com.rcl.nextshiki.search_people
import com.rcl.nextshiki.search_users
import com.rcl.nextshiki.search_characters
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

internal val SearchType.labelResource
    get() = when (this) {
        SearchType.Anime -> SharedRes.strings.search_anime
        SearchType.Manga -> SharedRes.strings.search_manga
        SearchType.Ranobe -> SharedRes.strings.search_ranobe
        SearchType.People -> SharedRes.strings.search_people
        SearchType.Users -> SharedRes.strings.search_users
        SearchType.Characters -> SharedRes.strings.search_characters
    }
