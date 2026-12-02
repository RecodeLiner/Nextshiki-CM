package com.rcl.nextshiki.components.newscomponent.newspage

import Nextshiki.resources.BuildConfig
import com.arkivanov.decompose.ComponentContext
import com.rcl.nextshiki.components.IWebUri
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.SearchScreenConfiguration.SearchedElementConfiguration
import com.rcl.nextshiki.models.searchobject.SearchCardModel
import com.rcl.nextshiki.models.searchobject.SearchType
import com.rcl.nextshiki.models.topics.HotTopics
import kotlinx.coroutines.flow.MutableStateFlow

class NewsPageComponent(
    context: ComponentContext,
    val topic: HotTopics,
    private val openDetail: (RootComponent.TopLevelConfiguration) -> Unit,
    private val goBack: () -> Unit
) : ComponentContext by context, IWebUri {
    fun navBack() {
        goBack()
    }

    fun navigateTo(cardModel: SearchCardModel, contentType: SearchType) {
        openDetail(
            SearchedElementConfiguration(
                cardModel = cardModel,
                contentType = contentType
            )
        )
    }

    override val currentLink = MutableStateFlow("${BuildConfig.DOMAIN}/forum/news/${topic.id?:"check"}")
}
