package com.rcl.nextshiki.components.searchcomponent.searchedelementscreen

import Nextshiki.resources.BuildConfig
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.arkivanov.essenty.lifecycle.doOnCreate
import com.rcl.nextshiki.components.IWebUri
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.SearchScreenConfiguration.SearchedElementConfiguration
import com.rcl.nextshiki.di.KtorRepository
import com.rcl.nextshiki.di.RepositoryModule
import com.rcl.nextshiki.di.language.LanguageModule
import com.rcl.nextshiki.di.language.LanguageRepo
import com.rcl.nextshiki.models.franchise.FranchiseModel
import com.rcl.nextshiki.models.searchobject.CommonSearchInterface
import com.rcl.nextshiki.models.searchobject.RolesClass
import com.rcl.nextshiki.models.searchobject.SearchCardModel
import com.rcl.nextshiki.models.searchobject.SearchType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TitleLoadState { Loading, Ready, Failed }

class SearchedElementComponent(
    cardModel: SearchCardModel,
    contentType: SearchType,
    context: ComponentContext,
    private val openDetail: (RootComponent.TopLevelConfiguration) -> Unit,
    private val goBack: () -> Unit,
) : ComponentContext by context {

    val vm = instanceKeeper.getOrCreate { SearchedElementViewModel(cardModel, contentType) }

    fun popBack() {
        goBack()
    }

    fun navigateTo(model: SearchCardModel, contentType: SearchType) {
        openDetail(
            SearchedElementConfiguration(
                cardModel = model,
                contentType = contentType
            )
        )
    }

    class SearchedElementViewModel(
        private val cardModel: SearchCardModel,
        val contentType: SearchType
    ) : InstanceKeeper.Instance, IWebUri {
        private val networkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val ktorRepository: KtorRepository = RepositoryModule.getKtorRepository()
        private val content = MutableStateFlow<CommonSearchInterface>(cardModel)
        private val status = MutableStateFlow(TitleLoadState.Loading)
        val languageRepo: LanguageRepo = LanguageModule.langRepo
        val searchedElement = content.asStateFlow()
        val loadState = status.asStateFlow()

        private val retries = MutableStateFlow(0)
        private var loadJob: Job? = null

        fun onCreate() {
            if (loadJob != null) return
            loadJob = networkScope.launch {
                combine(languageRepo.localeVar, retries) { locale, _ -> locale }.collectLatest { locale ->
                    load(locale)
                }
            }
        }

        fun retry() {
            if (status.compareAndSet(TitleLoadState.Failed, TitleLoadState.Loading)) retries.update { it + 1 }
        }

        override fun onDestroy() { networkScope.cancel() }

        private suspend fun load(locale: String) {
            status.value = TitleLoadState.Loading
            val id = cardModel.id.toString()
            try {
                when (contentType) {
                    SearchType.Anime -> loadMedia(locale, { ktorRepository.getAnimeById(id, locale) }) { title, roles, franchise ->
                        title.copy(rolesList = roles, franchiseModel = franchise)
                    }
                    SearchType.Manga -> loadMedia(locale, { ktorRepository.getMangaById(id, locale) }) { title, roles, franchise ->
                        title.copy(rolesList = roles, franchiseModel = franchise)
                    }
                    SearchType.Ranobe -> loadMedia(locale, { ktorRepository.getRanobeById(id, locale) }) { title, roles, franchise ->
                        title.copy(rolesList = roles, franchiseModel = franchise)
                    }
                    SearchType.People -> publish(ktorRepository.getPeopleById(id, locale))
                    SearchType.Users -> publish(ktorRepository.getUserById(id, isNickname = false, locale = locale))
                    SearchType.Characters -> publish(ktorRepository.getCharacter(id, locale))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                status.value = TitleLoadState.Failed
            }
        }

        private suspend fun <T : CommonSearchInterface> loadMedia(
            locale: String,
            fetch: suspend () -> T,
            enrich: (T, List<RolesClass>, FranchiseModel?) -> T,
        ) = coroutineScope {
            val id = cardModel.id.toString()
            val roles = async { optional { ktorRepository.getRolesById(id, contentType.apiPath, locale) }.orEmpty() }
            val franchise = async { optional { ktorRepository.getFranchise(id, contentType) } }
            val title = fetch()
            publish(title)
            content.value = enrich(title, roles.await(), franchise.await())
        }

        private fun publish(title: CommonSearchInterface) {
            content.value = title
            status.value = TitleLoadState.Ready
        }

        private suspend fun <T> optional(fetch: suspend () -> T): T? = try {
            fetch()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        override val currentLink =
            MutableStateFlow("${BuildConfig.DOMAIN}/${contentType.apiPath}/${cardModel.id}")
    }

    init {
        lifecycle.doOnCreate {
            vm.onCreate()
        }
    }
}
