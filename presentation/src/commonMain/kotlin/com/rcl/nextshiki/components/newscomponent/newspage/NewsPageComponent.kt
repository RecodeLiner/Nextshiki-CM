package com.rcl.nextshiki.components.newscomponent.newspage

import com.arkivanov.decompose.ComponentContext
import com.rcl.nextshiki.components.IWebUri
import com.rcl.nextshiki.models.searchobject.SearchCardModel
import com.rcl.nextshiki.domain.search.SearchType
import com.rcl.nextshiki.domain.news.NewsArticle
import kotlinx.coroutines.flow.MutableStateFlow

class NewsPageComponent(
    context: ComponentContext,
    val topic: NewsArticle,
    articleUrl: String,
    private val openDetail: (SearchCardModel, SearchType) -> Unit,
    private val goBack: () -> Unit
) : ComponentContext by context, IWebUri {
    fun navBack() {
        goBack()
    }

    fun navigateTo(cardModel: SearchCardModel, contentType: SearchType) = openDetail(cardModel, contentType)

    override val currentLink = MutableStateFlow(articleUrl)
}
