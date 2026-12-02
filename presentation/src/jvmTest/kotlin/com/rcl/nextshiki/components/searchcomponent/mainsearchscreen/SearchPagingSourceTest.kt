package com.rcl.nextshiki.components.searchcomponent.mainsearchscreen

import androidx.paging.PagingSource.LoadParams
import androidx.paging.PagingSource.LoadResult
import com.rcl.nextshiki.domain.search.GenreFilter
import com.rcl.nextshiki.domain.search.SearchBatch
import com.rcl.nextshiki.domain.search.SearchGenre
import com.rcl.nextshiki.domain.search.SearchHit
import com.rcl.nextshiki.domain.search.SearchQuery
import com.rcl.nextshiki.domain.search.SearchRepository
import com.rcl.nextshiki.domain.search.SearchType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking

class SearchPagingSourceTest {
    @Test
    fun passesTheQueryToTheDomainContractAndStopsAtTheLastPage() = runBlocking {
        val expectedQuery = SearchQuery(SearchType.Anime, "frieren", mapOf(1 to GenreFilter.Include, 2 to GenreFilter.Exclude))
        val hit = SearchHit(1, SearchType.Anime, "Frieren", null, null, "9")
        val fake = object : SearchRepository {
            override suspend fun search(query: SearchQuery, page: Int, pageSize: Int, locale: String): SearchBatch {
                assertEquals(expectedQuery, query)
                assertEquals(24, pageSize)
                assertEquals("ru", locale)
                return SearchBatch(listOf(hit.copy(id = page)), hasMore = page == 1)
            }

            override suspend fun genres(locale: String): List<SearchGenre> = emptyList()
        }
        val source = SearchPagingSource(fake, expectedQuery, pageSize = 24, locale = "ru")
        val first = assertIs<LoadResult.Page<Int, SearchHit>>(
            source.load(LoadParams.Refresh(key = null, loadSize = 24, placeholdersEnabled = false)),
        )
        assertEquals(listOf(hit), first.data)
        assertEquals(2, first.nextKey)
        val last = assertIs<LoadResult.Page<Int, SearchHit>>(
            source.load(LoadParams.Append(key = 2, loadSize = 24, placeholdersEnabled = false)),
        )
        assertEquals(listOf(hit.copy(id = 2)), last.data)
        assertNull(last.nextKey)
    }
}
