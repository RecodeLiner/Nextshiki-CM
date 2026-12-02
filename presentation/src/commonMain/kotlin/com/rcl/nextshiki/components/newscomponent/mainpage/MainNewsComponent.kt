package com.rcl.nextshiki.components.newscomponent.mainpage

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.arkivanov.essenty.lifecycle.doOnCreate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.asStateFlow
import com.rcl.nextshiki.components.IWebUri
import com.rcl.nextshiki.di.language.LanguageRepo
import com.rcl.nextshiki.domain.news.NewsArticle
import com.rcl.nextshiki.domain.news.NewsRepository
import com.rcl.nextshiki.domain.news.UpcomingEpisode
import com.rcl.nextshiki.domain.search.SearchType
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
    repository: NewsRepository,
    language: LanguageRepo,
    private val openArticle: (NewsArticle) -> Unit,
    private val openTitle: (Int, SearchType) -> Unit,
) : ComponentContext by context, IWebUri {
    override val currentLink = MutableStateFlow(repository.newsUrl)

    val vm = instanceKeeper.getOrCreate("MainNewsViewModel") { MainNewsViewModel(repository, language) }

    class MainNewsViewModel(
        private val repository: NewsRepository,
        val languageRepo: LanguageRepo,
    ) : InstanceKeeper.Instance {
        private val topicsState = MutableStateFlow<HomeSection<NewsArticle>>(HomeSection.Loading)
        private val calendarState = MutableStateFlow<HomeSection<UpcomingEpisode>>(HomeSection.Loading)
        val topics = topicsState.asStateFlow()
        val calendar = calendarState.asStateFlow()
        private val coroutine = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private var initialized = false

        fun getCurrentTime(
            time: Instant,
            timeInstance: Instant = Clock.System.now()
        ): Int {
            val duration = time - timeInstance
            return if (duration.isNegative()) -1 else duration.inWholeHours.toInt()
        }

        fun onCreate() {
            if (initialized) return
            initialized = true
            load(calendarState, repository::upcomingEpisodes)
            load(topicsState, repository::headlines)
        }

        fun retryCalendar() = retry(calendarState, repository::upcomingEpisodes)

        fun retryTopics() = retry(topicsState, repository::headlines)

        override fun onDestroy() {
            coroutine.cancel()
        }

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

    fun navigateToNews(topic: NewsArticle) = openArticle(topic)

    fun navigateToCard(id: Int, contentType: SearchType = SearchType.Anime) = openTitle(id, contentType)

    init {
        lifecycle.doOnCreate {
            vm.onCreate()
        }
    }
}
