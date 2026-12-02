package com.rcl.nextshiki.components.newscomponent.mainpage

import Nextshiki.resources.BuildConfig
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.arkivanov.essenty.lifecycle.doOnCreate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.asStateFlow
import com.rcl.nextshiki.components.IWebUri
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.MainScreenConfiguration.NewsPageConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.SearchScreenConfiguration.SearchedElementConfiguration
import com.rcl.nextshiki.components.newscomponent.mainpage.subelements.CardElement
import com.rcl.nextshiki.di.KtorRepository
import com.rcl.nextshiki.di.RepositoryModule
import com.rcl.nextshiki.di.language.LanguageModule
import com.rcl.nextshiki.di.language.LanguageRepo
import com.rcl.nextshiki.models.searchobject.SearchCardModel
import com.rcl.nextshiki.models.searchobject.SearchType
import com.rcl.nextshiki.models.topics.ForumType
import com.rcl.nextshiki.models.topics.HotTopics
import com.rcl.nextshiki.utils.getValidUrlByLink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

sealed interface HomeSection<out T> {
    data object Loading : HomeSection<Nothing>
    data object Failed : HomeSection<Nothing>
    data class Ready<T>(val items: List<T>) : HomeSection<T>
}

class MainNewsComponent(
    context: ComponentContext,
    private val openDetail: (RootComponent.TopLevelConfiguration) -> Unit
) : ComponentContext by context, IWebUri {
    override val currentLink = MutableStateFlow("${BuildConfig.DOMAIN}/forum/news")

    val vm = instanceKeeper.getOrCreate { MainNewsViewModel() }

    class MainNewsViewModel() : InstanceKeeper.Instance {
        private val ktorRepository: KtorRepository = RepositoryModule.getKtorRepository()
        val languageRepo: LanguageRepo = LanguageModule.langRepo
        private val topicsState = MutableStateFlow<HomeSection<HotTopics>>(HomeSection.Loading)
        private val calendarState = MutableStateFlow<HomeSection<CardElement>>(HomeSection.Loading)
        val topics = topicsState.asStateFlow()
        val calendar = calendarState.asStateFlow()
        private val coroutine = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun getCurrentTime(
            time: String,
            timeInstance: Instant = Clock.System.now()
        ): Int {
            val eventInstant = Instant.parse(time)
            val duration = eventInstant.minus(timeInstance)
            return if (duration.isNegative()) -1 else duration.inWholeHours.toInt()
        }

        fun onCreate() {
            load(calendarState, ::loadCalendar)
            load(topicsState, ::loadTopics)
        }

        fun retryCalendar() = retry(calendarState, ::loadCalendar)

        fun retryTopics() = retry(topicsState, ::loadTopics)

        override fun onDestroy() {
            coroutine.cancel()
        }

        private suspend fun loadTopics() = ktorRepository.getTopics(forum = ForumType.News)

        private suspend fun loadCalendar() = ktorRepository.getCalendar().mapNotNull { model ->
            val anime = model.anime ?: return@mapNotNull null
            val id = anime.id ?: return@mapNotNull null
            val name = anime.name ?: anime.russian ?: return@mapNotNull null
            val nextEpisodeAt = model.nextEpisodeAt ?: return@mapNotNull null
            if (Instant.parseOrNull(nextEpisodeAt) == null) return@mapNotNull null
            CardElement(
                id = id,
                name = name,
                russian = anime.russian ?: name,
                imageLink = anime.image?.preview?.let { getValidUrlByLink(it, BuildConfig.DOMAIN) }.orEmpty(),
                nextEpisodeAt = nextEpisodeAt,
            )
        }.distinctBy { it.id }

        private fun <T> retry(state: MutableStateFlow<HomeSection<T>>, fetch: suspend () -> List<T>) {
            if (state.compareAndSet(HomeSection.Failed, HomeSection.Loading)) load(state, fetch)
        }

        private fun <T> load(state: MutableStateFlow<HomeSection<T>>, fetch: suspend () -> List<T>) {
            coroutine.launch {
                state.value = try {
                    HomeSection.Ready(fetch())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    HomeSection.Failed
                }
            }
        }
    }

    fun navigateToNews(topic: HotTopics) {
        openDetail(NewsPageConfiguration(topic))
    }

    fun navigateToCard(id: Int, contentType: SearchType = SearchType.Anime) {
        openDetail(
            SearchedElementConfiguration(
                contentType = contentType,
                cardModel = SearchCardModel(id = id, searchType = contentType)
            )
        )
    }


    init {
        lifecycle.doOnCreate {
            vm.onCreate()
        }
    }
}
