package com.rcl.nextshiki.domain.search

interface SearchRepository {
    suspend fun search(query: SearchQuery, page: Int, pageSize: Int, locale: String): SearchBatch
    suspend fun genres(locale: String): List<SearchGenre>
}

enum class SearchType {
    Anime, Manga, Ranobe, People, Users, Characters;

    val supportsGenreFilters: Boolean
        get() = this == Anime || this == Manga || this == Ranobe
}

enum class GenreFilter { Include, Exclude }

data class SearchQuery(
    val type: SearchType,
    val query: String,
    val genres: Map<Int, GenreFilter> = emptyMap(),
) {
    val needsQuery: Boolean get() = !type.supportsGenreFilters && query.isBlank()
}

data class SearchHit(
    val id: Int,
    val type: SearchType,
    val name: String?,
    val russianName: String?,
    val posterUrl: String?,
    val score: String?,
)

data class SearchBatch(val items: List<SearchHit>, val hasMore: Boolean)

data class SearchGenre(val id: Int, val name: String?, val russianName: String?, val type: SearchType?) {
    fun appliesTo(searchType: SearchType): Boolean {
        val expected = if (searchType == SearchType.Ranobe) SearchType.Manga else searchType
        return type == null || type == expected
    }
}
