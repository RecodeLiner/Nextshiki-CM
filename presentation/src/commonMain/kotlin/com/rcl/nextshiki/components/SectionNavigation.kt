package com.rcl.nextshiki.components

import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.MainScreenConfiguration.MainNewsConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.MainScreenConfiguration.NewsPageConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.ProfileScreenConfiguration.MainProfileConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.SearchScreenConfiguration.MainSearchConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.SearchScreenConfiguration.SearchedElementConfiguration

val TopLevelConfiguration.isSectionRoot: Boolean
    get() = this == MainNewsConfiguration || this == MainSearchConfiguration || this == MainProfileConfiguration

internal fun List<TopLevelConfiguration>.activateSection(section: TopLevelConfiguration): List<TopLevelConfiguration> {
    val index = indexOfLast { it == section }
    if (index < 0) return this + section
    val nextRoot = (index + 1 until size).firstOrNull { this[it].isSectionRoot } ?: size
    if (nextRoot == size) return take(index + 1)
    return take(index) + drop(nextRoot) + subList(index, nextRoot)
}

internal fun List<TopLevelConfiguration>.openDetail(
    configuration: TopLevelConfiguration,
    replaceSelection: Boolean,
): List<TopLevelConfiguration> {
    val rootIndex = indexOfLast { it.isSectionRoot }
    val root = getOrNull(rootIndex)
    val detail = if (configuration is SearchedElementConfiguration && root != null) {
        configuration.copy(origin = root.topLevelType)
    } else configuration
    val existing = (rootIndex + 1 until size).firstOrNull { this[it].sameDestination(detail) }
    if (!replaceSelection) return if (existing == null) this + detail else take(existing + 1)
    return take(rootIndex + 1) + (existing?.let { this[it] } ?: detail)
}

private fun TopLevelConfiguration.sameDestination(other: TopLevelConfiguration): Boolean = when {
    this is SearchedElementConfiguration && other is SearchedElementConfiguration ->
        contentType == other.contentType && cardModel.id == other.cardModel.id
    this is NewsPageConfiguration && other is NewsPageConfiguration && topic.id != null ->
        topic.id == other.topic.id
    else -> this == other
}
