package com.rcl.nextshiki.components.searchcomponent.mainsearchscreen

import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.map
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.SearchScreenConfiguration.SearchedElementConfiguration
import com.rcl.nextshiki.di.KtorRepository
import com.rcl.nextshiki.di.RepositoryModule
import com.rcl.nextshiki.di.language.LanguageModule
import com.rcl.nextshiki.di.language.LanguageRepo
import com.rcl.nextshiki.di.paging.SearchPagingSource
import com.rcl.nextshiki.models.genres.ETriState
import com.rcl.nextshiki.models.genres.ListGenresItem
import com.rcl.nextshiki.models.searchobject.SearchCardModel
import com.rcl.nextshiki.models.searchobject.SearchListItem
import com.rcl.nextshiki.models.searchobject.SearchType
import com.rcl.nextshiki.models.universal.Image
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainSearchComponent(
    context: ComponentContext,
    private val openDetail: (RootComponent.TopLevelConfiguration) -> Unit,
) : ComponentContext by context {
    val vm = instanceKeeper.getOrCreate { MainSearchViewModel() }

    class MainSearchViewModel : InstanceKeeper.Instance {
        private val ktorRepository: KtorRepository = RepositoryModule.getKtorRepository()
        val languageRepo: LanguageRepo = LanguageModule.langRepo
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val mutableType = MutableStateFlow(SearchType.Anime)
        private val mutableText = MutableStateFlow("")
        private val mutableGenres = MutableStateFlow<GenreCatalog>(GenreCatalog.Idle)
        private val mutableFilters = MutableStateFlow<Map<SearchType, Map<Int, ETriState>>>(emptyMap())
        val currentType = mutableType.asStateFlow()
        val text = mutableText.asStateFlow()
        val genres = mutableGenres.asStateFlow()
        val filters = mutableFilters.asStateFlow()

        @OptIn(FlowPreview::class)
        val criteria = combine(text, currentType, filters) { value, type, choices ->
            SearchCriteria(type, value.trim(), choices[type].orEmpty())
        }.distinctUntilChanged()
            .debounce { if (it.query.isEmpty()) 0L else 300L }
            .stateIn(scope, SharingStarted.Eagerly, SearchCriteria(SearchType.Anime, ""))

        @OptIn(ExperimentalCoroutinesApi::class)
        val pagingDataFlow = combine(criteria, languageRepo.localeVar, ::Pair).flatMapLatest { (request, locale) ->
            if (request.needsQuery) {
                flowOf(PagingData.empty<SearchCardModel>())
            } else {
                val pageSize = 24
                Pager(PagingConfig(
                    pageSize = pageSize,
                    initialLoadSize = pageSize,
                    prefetchDistance = 1,
                    enablePlaceholders = false,
                )) {
                    SearchPagingSource(
                        repository = ktorRepository,
                        searchType = request.type,
                        search = request.query,
                        limit = pageSize,
                        locale = locale,
                        additionalParams = request.genreParameter()?.let { mapOf("genre" to it) }.orEmpty(),
                    )
                }.flow.map { page -> page.map { it.toSearchCard(request.type) } }
            }
        }.cachedIn(scope)

        fun loadGenres() {
            val current = mutableGenres.value
            if (current != GenreCatalog.Idle && current != GenreCatalog.Failed) return
            if (!mutableGenres.compareAndSet(current, GenreCatalog.Loading)) return
            scope.launch {
                mutableGenres.value = try {
                    GenreCatalog.Ready(ktorRepository.getGenres(languageRepo.localeVar.value).filter { it.id != null }.distinctBy { it.id })
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    GenreCatalog.Failed
                }
            }
        }

        fun applyFilters(type: SearchType, values: Map<Int, ETriState>) {
            if (!type.supportsGenreFilters) return
            mutableFilters.update { selection -> selection + (type to values.filterValues { it != ETriState.NONE }) }
        }

        fun onSearchBarValueChange(value: String) { mutableText.value = value }

        fun updateType(type: SearchType) { mutableType.value = type }

        override fun onDestroy() { scope.cancel() }
    }

    fun navigateToSearchedObject(searchModel: SearchCardModel, contentType: SearchType) {
        openDetail(
            SearchedElementConfiguration(
                cardModel = searchModel,
                contentType = contentType
            )
        )
    }

}

sealed interface GenreCatalog {
    data object Idle : GenreCatalog
    data object Loading : GenreCatalog
    data object Failed : GenreCatalog
    data class Ready(val items: List<ListGenresItem>) : GenreCatalog
}

val SearchType.supportsGenreFilters: Boolean
    get() = this == SearchType.Anime || this == SearchType.Manga || this == SearchType.Ranobe

data class SearchCriteria(val type: SearchType, val query: String, val genres: Map<Int, ETriState> = emptyMap()) {
    val needsQuery: Boolean get() = !type.supportsGenreFilters && query.isBlank()

    fun genreParameter(): String? = genres.entries.sortedBy { it.key }.mapNotNull { (id, state) ->
        when (state) {
            ETriState.ON -> id.toString()
            ETriState.OFF -> "!$id"
            ETriState.NONE -> null
        }
    }.takeIf { it.isNotEmpty() }?.joinToString(",")
}

private fun SearchListItem.toSearchCard(type: SearchType): SearchCardModel {
    return SearchCardModel(
        image = this.image ?: Image(),
        english = this.name,
        russian = this.russian,
        searchType = type,
        id = this.id ?: 0,
        score = this.score,
    )
}
