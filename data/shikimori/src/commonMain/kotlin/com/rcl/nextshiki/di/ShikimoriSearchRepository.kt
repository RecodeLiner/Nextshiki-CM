package com.rcl.nextshiki.di

import Nextshiki.resources.BuildConfig.DOMAIN
import com.rcl.nextshiki.domain.search.GenreFilter
import com.rcl.nextshiki.domain.search.SearchBatch
import com.rcl.nextshiki.domain.search.SearchGenre
import com.rcl.nextshiki.domain.search.SearchHit
import com.rcl.nextshiki.domain.search.SearchQuery
import com.rcl.nextshiki.domain.search.SearchRepository
import com.rcl.nextshiki.domain.search.SearchType
import com.rcl.nextshiki.models.searchobject.SearchListItem
import com.rcl.nextshiki.utils.getValidImageUrl

class ShikimoriSearchRepository(private val repository: KtorRepository) : SearchRepository {
    override suspend fun search(query: SearchQuery, page: Int, pageSize: Int, locale: String): SearchBatch {
        val search = query.query
        val genres = query.genres.entries.sortedBy { it.key }.joinToString(",") { (id, filter) ->
            if (filter == GenreFilter.Exclude) "!$id" else id.toString()
        }.ifEmpty { null }
        val result = when (query.type) {
            SearchType.Anime -> repository.searchAnime(
                search = search, page = page, limit = pageSize, genre = genres, locale = locale,
            ).asSearchPage(pageSize)
            SearchType.Manga -> repository.searchManga(
                search = search, page = page, limit = pageSize, genre = genres, locale = locale,
            ).asSearchPage(pageSize)
            SearchType.Ranobe -> repository.searchRanobe(
                search = search, page = page, limit = pageSize, genre = genres, locale = locale,
            ).asSearchPage(pageSize)
            SearchType.People -> repository.searchPeoplePage(search = search, page = page, limit = pageSize, locale = locale)
            SearchType.Characters -> repository.searchCharactersPage(search = search, page = page, limit = pageSize, locale = locale)
            SearchType.Users -> repository.searchUser(search = search, page = page, limit = pageSize, locale = locale)
                .asSearchPage(pageSize)
        }
        val items = result.items.mapNotNull { item ->
            val id = item.id ?: return@mapNotNull null
            SearchHit(id, query.type, item.name, item.russian, item.image?.let { getValidImageUrl(it, DOMAIN) }, item.score)
        }.distinctBy { it.id }
        return SearchBatch(items, result.hasMore && items.isNotEmpty())
    }

    private fun List<SearchListItem>.asSearchPage(pageSize: Int): SearchPage =
        SearchPage(this, hasMore = size == pageSize)

    override suspend fun genres(locale: String): List<SearchGenre> =
        repository.getGenres(locale).mapNotNull { genre ->
            val id = genre.id ?: return@mapNotNull null
            val type = when ((genre.entryType ?: genre.kind)?.lowercase()) {
                "anime" -> SearchType.Anime
                "manga" -> SearchType.Manga
                else -> null
            }
            SearchGenre(id, genre.name, genre.russian, type)
        }.distinctBy { it.id }
}
