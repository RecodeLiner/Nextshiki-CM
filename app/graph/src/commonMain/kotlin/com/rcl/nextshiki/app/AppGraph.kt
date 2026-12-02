package com.rcl.nextshiki.app

import com.arkivanov.decompose.DecomposeSettings
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.components.auth.SessionManager
import com.rcl.nextshiki.di.KtorRepository
import com.rcl.nextshiki.di.ShikimoriNewsRepository
import com.rcl.nextshiki.di.ShikimoriSession
import com.rcl.nextshiki.di.ShikimoriSearchRepository
import com.rcl.nextshiki.di.clipboard.IClipboard
import com.rcl.nextshiki.di.createShikimoriRepository
import com.rcl.nextshiki.di.language.LanguageRepo
import com.rcl.nextshiki.di.settings.ISettingsRepo
import com.rcl.nextshiki.domain.news.NewsRepository
import com.rcl.nextshiki.domain.search.SearchRepository
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

fun createAppGraph(settings: SettingsRepositoryFactory, clipboard: IClipboard): AppGraph {
    DecomposeSettings.settings = DecomposeSettings.settings.copy(duplicateConfigurationsEnabled = true)
    return createGraphFactory<AppGraph.Factory>().create(settings, clipboard)
}

fun interface SettingsRepositoryFactory {
    fun create(scope: CoroutineScope): ISettingsRepo
}

fun AppGraph.close() {
    applicationScope.cancel()
    repository.close()
}

@DependencyGraph
@SingleIn(ApplicationScope::class)
interface AppGraph {
    val applicationScope: CoroutineScope
    val repository: KtorRepository
    val language: LanguageRepo
    val sessionManager: SessionManager
    val rootComponentFactory: RootComponent.Factory

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides settings: SettingsRepositoryFactory, @Provides clipboard: IClipboard): AppGraph
    }

    @Provides
    @SingleIn(ApplicationScope::class)
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Provides
    @SingleIn(ApplicationScope::class)
    fun provideSettings(scope: CoroutineScope, factory: SettingsRepositoryFactory): ISettingsRepo = factory.create(scope)

    @Provides
    @SingleIn(ApplicationScope::class)
    fun provideSession(): ShikimoriSession = ShikimoriSession()

    @Provides
    @SingleIn(ApplicationScope::class)
    fun provideRepository(session: ShikimoriSession): KtorRepository = createShikimoriRepository(session)

    @Provides
    @SingleIn(ApplicationScope::class)
    fun provideLanguage(): LanguageRepo = LanguageRepo()

    @Provides
    @SingleIn(ApplicationScope::class)
    fun provideSessionManager(
        scope: CoroutineScope,
        repository: KtorRepository,
        session: ShikimoriSession,
        settings: ISettingsRepo,
    ): SessionManager = SessionManager(scope, session, settings, repository::exchangeToken, repository::signOut)

    @Provides
    @SingleIn(ApplicationScope::class)
    fun provideSearchRepository(repository: KtorRepository): SearchRepository = ShikimoriSearchRepository(repository)

    @Provides
    @SingleIn(ApplicationScope::class)
    fun provideNewsRepository(repository: KtorRepository): NewsRepository = ShikimoriNewsRepository(repository)

    @Provides
    fun provideRootComponentFactory(
        repository: KtorRepository,
        searchRepository: SearchRepository,
        newsRepository: NewsRepository,
        session: ShikimoriSession,
        language: LanguageRepo,
        sessionManager: SessionManager,
        clipboard: IClipboard,
    ): RootComponent.Factory = RootComponent.Factory(repository, searchRepository, newsRepository, session, language, sessionManager, clipboard)
}

internal object ApplicationScope
