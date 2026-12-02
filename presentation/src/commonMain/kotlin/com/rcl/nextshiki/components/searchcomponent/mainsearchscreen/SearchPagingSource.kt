package com.rcl.nextshiki.components.searchcomponent.mainsearchscreen

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.rcl.nextshiki.domain.search.SearchHit
import com.rcl.nextshiki.domain.search.SearchQuery
import com.rcl.nextshiki.domain.search.SearchRepository
import kotlinx.coroutines.CancellationException

internal class SearchPagingSource(
    private val repository: SearchRepository,
    private val query: SearchQuery,
    private val pageSize: Int,
    private val locale: String,
) : PagingSource<Int, SearchHit>() {
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, SearchHit> {
        val page = params.key ?: 1
        return try {
            val result = repository.search(query, page, pageSize, locale)
            LoadResult.Page(
                data = result.items,
                prevKey = null,
                nextKey = if (result.hasMore) page + 1 else null,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            LoadResult.Error(error)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, SearchHit>): Int? = null
}
