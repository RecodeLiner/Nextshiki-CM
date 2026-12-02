package com.rcl.nextshiki.components.searchcomponent.mainsearchscreen

import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.rcl.nextshiki.di.language.LanguageRepo
import com.rcl.nextshiki.domain.search.GenreFilter
import com.rcl.nextshiki.domain.search.SearchGenre
import com.rcl.nextshiki.domain.search.SearchHit
import com.rcl.nextshiki.domain.search.SearchQuery
import com.rcl.nextshiki.domain.search.SearchRepository
import com.rcl.nextshiki.domain.search.SearchType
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainSearchComponent(
    context: ComponentContext,
    repository: SearchRepository,
    language: LanguageRepo,
    private val openDetail: (SearchHit) -> Unit,
) : ComponentContext by context {
    val vm = instanceKeeper.getOrCreate("MainSearchViewModel") { MainSearchViewModel(repository, language) }

    class MainSearchViewModel(
        private val repository: SearchRepository,
        val languageRepo: LanguageRepo,
    ) : InstanceKeeper.Instance {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val mutableType = MutableStateFlow(SearchType.Anime)
        private val mutableText = MutableStateFlow("")
        private val mutableGenres = MutableStateFlow<GenreCatalog>(GenreCatalog.Idle)
        private val mutableFilters = MutableStateFlow<Map<SearchType, Map<Int, GenreFilter>>>(emptyMap())
        val currentType = mutableType.asStateFlow()
        val text = mutableText.asStateFlow()
        val genres = mutableGenres.asStateFlow()
        val filters = mutableFilters.asStateFlow()

        @OptIn(FlowPreview::class)
        val criteria = combine(text, currentType, filters) { value, type, choices ->
            SearchQuery(type, value.trim(), choices[type].orEmpty())
        }.distinctUntilChanged()
            .debounce { if (it.query.isEmpty()) 0L else 300L }
            .stateIn(scope, SharingStarted.Eagerly, SearchQuery(SearchType.Anime, ""))

        @OptIn(ExperimentalCoroutinesApi::class)
        val pagingDataFlow = combine(criteria, languageRepo.localeVar, ::Pair).flatMapLatest { (request, locale) ->
            if (request.needsQuery) {
                flowOf(PagingData.empty<SearchHit>())
            } else {
                val pageSize = 24
                Pager(PagingConfig(
                    pageSize = pageSize,
                    initialLoadSize = pageSize,
                    prefetchDistance = 1,
                    enablePlaceholders = false,
                )) {
                    SearchPagingSource(repository, request, pageSize, locale)
                }.flow
            }
        }.cachedIn(scope)

        fun loadGenres() {
            val current = mutableGenres.value
            if (current != GenreCatalog.Idle && current != GenreCatalog.Failed) return
            if (!mutableGenres.compareAndSet(current, GenreCatalog.Loading)) return
            scope.launch {
                mutableGenres.value = try {
                    GenreCatalog.Ready(repository.genres(languageRepo.localeVar.value))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    GenreCatalog.Failed
                }
            }
        }

        fun applyFilters(type: SearchType, values: Map<Int, GenreFilter>) {
            if (!type.supportsGenreFilters) return
            mutableFilters.update { selection -> selection + (type to values) }
        }

        fun onSearchBarValueChange(value: String) { mutableText.value = value }

        fun updateType(type: SearchType) { mutableType.value = type }

        override fun onDestroy() { scope.cancel() }
    }

    fun navigateToSearchedObject(hit: SearchHit) = openDetail(hit)
}

sealed interface GenreCatalog {
    data object Idle : GenreCatalog
    data object Loading : GenreCatalog
    data object Failed : GenreCatalog
    data class Ready(val items: List<SearchGenre>) : GenreCatalog
}
