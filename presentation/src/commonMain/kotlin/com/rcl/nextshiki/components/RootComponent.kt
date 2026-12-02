package com.rcl.nextshiki.components

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.active
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.essenty.lifecycle.doOnStart
import com.rcl.nextshiki.components.auth.SessionManager
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.MainScreenConfiguration.NewsPageConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.SearchScreenConfiguration.SearchedElementConfiguration
import com.rcl.nextshiki.components.newscomponent.mainpage.MainNewsComponent
import com.rcl.nextshiki.components.newscomponent.newspage.NewsArticleNavigationSerializer
import com.rcl.nextshiki.components.newscomponent.newspage.NewsPageComponent
import com.rcl.nextshiki.components.profilecomponent.historypage.ProfileHistoryComponent
import com.rcl.nextshiki.components.profilecomponent.mainprofile.MainProfileComponent
import com.rcl.nextshiki.components.profilecomponent.settings.SettingsComponent
import com.rcl.nextshiki.components.searchcomponent.mainsearchscreen.MainSearchComponent
import com.rcl.nextshiki.components.searchcomponent.searchedelementscreen.SearchedElementComponent
import com.rcl.nextshiki.di.KtorRepository
import com.rcl.nextshiki.di.ShikimoriSession
import com.rcl.nextshiki.di.clipboard.IClipboard
import com.rcl.nextshiki.di.language.LanguageRepo
import com.rcl.nextshiki.models.searchobject.SearchCardModel
import com.rcl.nextshiki.models.universal.Image
import com.rcl.nextshiki.domain.news.NewsArticle
import com.rcl.nextshiki.domain.news.NewsRepository
import com.rcl.nextshiki.domain.search.SearchRepository
import com.rcl.nextshiki.domain.search.SearchType
import io.github.aakira.napier.DebugAntilog
import io.github.aakira.napier.Napier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable

class RootComponent private constructor(
    context: ComponentContext,
    private val repository: KtorRepository,
    private val searchRepository: SearchRepository,
    private val newsRepository: NewsRepository,
    private val session: ShikimoriSession,
    val languageRepo: LanguageRepo,
    private val sessionManager: SessionManager,
    private val clipboard: IClipboard,
) : ComponentContext by context, IWebUri {
    class Factory(
        private val repository: KtorRepository,
        private val searchRepository: SearchRepository,
        private val newsRepository: NewsRepository,
        private val session: ShikimoriSession,
        private val language: LanguageRepo,
        private val sessionManager: SessionManager,
        private val clipboard: IClipboard,
    ) {
        fun create(context: ComponentContext): RootComponent =
            RootComponent(context, repository, searchRepository, newsRepository, session, language, sessionManager, clipboard)
    }

    private val navigator = StackNavigation<TopLevelConfiguration>()

    val childStack = childStack(
        source = navigator,
        serializer = TopLevelConfiguration.serializer(),
        initialConfiguration = TopLevelConfiguration.MainScreenConfiguration.MainNewsConfiguration,
        handleBackButton = true,
        childFactory = ::createChild
    )

    init {
        lifecycle.doOnStart { sessionManager.restoreIfNeeded() }
    }

    fun handleDeepLink(link: String) {
        Napier.i("Link is $link")
    }

    fun onBack() {
        navigator.pop()
    }

    fun navigateTo(config: TopLevelConfiguration) {
        navigator.navigate(transformer = { stack -> stack.activateSection(config) }, onComplete = { _, _ -> })
    }

    private fun selectDetail(section: TopLevelConfiguration, configuration: TopLevelConfiguration) {
        navigator.navigate(
            transformer = { stack ->
                if (stack.lastOrNull { it.isSectionRoot } == section) {
                    stack.openDetail(configuration, replaceSelection = true)
                } else stack
            },
            onComplete = { _, _ -> },
        )
    }

    private fun pushDetail(source: TopLevelConfiguration, configuration: TopLevelConfiguration) {
        navigator.navigate(
            transformer = { stack ->
                if (stack.lastOrNull() == source) stack.openDetail(configuration, replaceSelection = false) else stack
            },
            onComplete = { _, _ -> },
        )
    }

    private fun createChild(
        config: TopLevelConfiguration,
        context: ComponentContext,
    ): TopLevelChild {
        return when (config) {
            is TopLevelConfiguration.MainScreenConfiguration.MainNewsConfiguration ->
                TopLevelChild.MainScreenChild.MainNewsChild(
                    MainNewsComponent(
                        context = context,
                        repository = newsRepository,
                        language = languageRepo,
                        openArticle = { selectDetail(config, NewsPageConfiguration(it)) },
                        openTitle = { id, type ->
                            selectDetail(config, SearchedElementConfiguration(SearchCardModel(id = id, searchType = type), type))
                        },
                    )
                )

            is TopLevelConfiguration.MainScreenConfiguration.NewsPageConfiguration ->
                TopLevelChild.MainScreenChild.NewsPageChild(
                    NewsPageComponent(
                        context = context,
                        topic = config.topic,
                        articleUrl = newsRepository.articleUrl(config.topic.id),
                        openDetail = { card, type -> pushDetail(config, SearchedElementConfiguration(card, type)) },
                        goBack = ::onBack
                    )
                )

            is TopLevelConfiguration.SearchScreenConfiguration.MainSearchConfiguration ->
                TopLevelChild.SearchScreenChild.MainSearchScreenChild(
                    MainSearchComponent(
                        context = context,
                        repository = searchRepository,
                        language = languageRepo,
                        openDetail = { hit ->
                            selectDetail(config, TopLevelConfiguration.SearchScreenConfiguration.SearchedElementConfiguration(
                                cardModel = SearchCardModel(
                                    id = hit.id,
                                    image = Image(original = hit.posterUrl),
                                    english = hit.name,
                                    russian = hit.russianName,
                                    searchType = hit.type,
                                    score = hit.score,
                                ),
                                contentType = hit.type,
                            ))
                        },
                    )
                )

            is TopLevelConfiguration.SearchScreenConfiguration.SearchedElementConfiguration ->
                TopLevelChild.SearchScreenChild.SearchedElementChild(
                    SearchedElementComponent(
                        context = context,
                        contentType = config.contentType,
                        cardModel = config.cardModel,
                        repository = repository,
                        language = languageRepo,
                        openDetail = { pushDetail(config, it) },
                        goBack = ::onBack
                    )
                )

            is TopLevelConfiguration.ProfileScreenConfiguration.MainProfileConfiguration ->
                TopLevelChild.ProfileScreenChild.MainProfileScreenChild(
                    MainProfileComponent(
                        context = context,
                        openDetail = { selectDetail(config, it) },
                        repository = repository,
                        language = languageRepo,
                        sessionManager = sessionManager,
                        session = session,
                        clipboard = clipboard,
                    )
                )

            is TopLevelConfiguration.ProfileScreenConfiguration.ProfileHistoryConfiguration ->
                TopLevelChild.ProfileScreenChild.ProfileHistoryScreenChild(
                    ProfileHistoryComponent(context = context, navigator = navigator)
                )

            is TopLevelConfiguration.ProfileScreenConfiguration.SettingsProfileConfiguration ->
                TopLevelChild.ProfileScreenChild.SettingsScreenChild(
                    SettingsComponent(
                        context = context,
                        navigator = navigator,
                        clipboard = clipboard,
                        session = session,
                    )
                )

        }
    }

    sealed class TopLevelChild {
        data object MainScreenChild : TopLevelChild() {
            data class MainNewsChild(val component: MainNewsComponent) : TopLevelChild()
            data class NewsPageChild(val component: NewsPageComponent) : TopLevelChild()
        }

        data object SearchScreenChild : TopLevelChild() {
            data class MainSearchScreenChild(val component: MainSearchComponent) : TopLevelChild()
            data class SearchedElementChild(val component: SearchedElementComponent) :
                TopLevelChild()
        }

        data object ProfileScreenChild : TopLevelChild() {
            data class MainProfileScreenChild(val component: MainProfileComponent) : TopLevelChild()
            data class ProfileHistoryScreenChild(val component: ProfileHistoryComponent) :
                TopLevelChild()

            data class SettingsScreenChild(val component: SettingsComponent) : TopLevelChild()
        }
    }

    @Serializable
    sealed interface TopLevelConfiguration {
        val topLevelType: TopLevelType

        @Serializable
        sealed interface MainScreenConfiguration : TopLevelConfiguration {
            override val topLevelType: TopLevelType
                get() = TopLevelType.MAIN_SCREEN

            @Serializable
            data object MainNewsConfiguration : MainScreenConfiguration

            @Serializable
            data class NewsPageConfiguration(
                @Serializable(with = NewsArticleNavigationSerializer::class)
                val topic: NewsArticle,
            ) : MainScreenConfiguration
        }

        @Serializable
        sealed interface SearchScreenConfiguration : TopLevelConfiguration {
            override val topLevelType: TopLevelType
                get() = TopLevelType.SEARCH_SCREEN

            @Serializable
            data object MainSearchConfiguration : SearchScreenConfiguration

            @Serializable
            data class SearchedElementConfiguration(
                val cardModel: SearchCardModel,
                val contentType: SearchType,
                val origin: TopLevelType = TopLevelType.SEARCH_SCREEN,
            ) :
                SearchScreenConfiguration {
                override val topLevelType: TopLevelType get() = origin
            }
        }

        @Serializable
        sealed interface ProfileScreenConfiguration : TopLevelConfiguration {
            override val topLevelType: TopLevelType
                get() = TopLevelType.PROFILE_SCREEN

            @Serializable
            data object MainProfileConfiguration : ProfileScreenConfiguration

            @Serializable
            data object ProfileHistoryConfiguration : ProfileScreenConfiguration

            @Serializable
            data object SettingsProfileConfiguration : ProfileScreenConfiguration
        }
    }

    enum class TopLevelType {
        MAIN_SCREEN,
        SEARCH_SCREEN,
        PROFILE_SCREEN
    }

    override val currentLink = MutableStateFlow(
        (childStack.active.instance as? IWebUri)?.currentLink?.value ?: ""
    )
}

fun setupNapier() {
    Napier.base(DebugAntilog())
}
