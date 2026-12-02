package com.rcl.nextshiki.di

import Nextshiki.resources.BuildConfig
import com.rcl.nextshiki.di.ShikimoriPosters.Catalog
import com.rcl.nextshiki.models.calendar.CalendarModel
import com.rcl.nextshiki.models.currentuser.CurrUserModel
import com.rcl.nextshiki.models.currentuser.TokenModel
import com.rcl.nextshiki.models.franchise.FranchiseModel
import com.rcl.nextshiki.models.friends.FriendModel
import com.rcl.nextshiki.models.genres.ListGenresItem
import com.rcl.nextshiki.models.history.HistoryModel
import com.rcl.nextshiki.models.searchobject.PeopleKind
import com.rcl.nextshiki.models.searchobject.RolesClass
import com.rcl.nextshiki.models.searchobject.SearchListItem
import com.rcl.nextshiki.domain.search.SearchType
import com.rcl.nextshiki.models.searchobject.anime.AnimeDuration
import com.rcl.nextshiki.models.searchobject.anime.AnimeKind
import com.rcl.nextshiki.models.searchobject.anime.AnimeMyListState
import com.rcl.nextshiki.models.searchobject.anime.AnimeObject
import com.rcl.nextshiki.models.searchobject.anime.AnimeOrder
import com.rcl.nextshiki.models.searchobject.anime.AnimeRating
import com.rcl.nextshiki.models.searchobject.anime.AnimeStatus
import com.rcl.nextshiki.models.searchobject.characters.CharacterModel
import com.rcl.nextshiki.models.searchobject.manga.MangaKind
import com.rcl.nextshiki.models.searchobject.manga.MangaObject
import com.rcl.nextshiki.models.searchobject.manga.MangaOrder
import com.rcl.nextshiki.models.searchobject.manga.MangaStatus
import com.rcl.nextshiki.models.searchobject.people.PeopleObject
import com.rcl.nextshiki.models.searchobject.ranobe.RanobeObject
import com.rcl.nextshiki.models.searchobject.users.UserObject
import com.rcl.nextshiki.models.topics.ForumType
import com.rcl.nextshiki.models.topics.HotTopics
import com.rcl.nextshiki.models.topics.LinkedTypes
import com.rcl.nextshiki.models.topics.User
import com.rcl.nextshiki.utils.Platform
import com.rcl.nextshiki.utils.getCurrentPlatform
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.http.encodeURLQueryComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

internal const val OAUTH_TOKEN_PATH = "/oauth/token"

data class SearchPage(val items: List<SearchListItem>, val hasMore: Boolean)

class KtorRepository(private val httpClient: HttpClient) {
    private val baseUrl = BuildConfig.DOMAIN
    private val graphQl = ShikimoriGraphQl(httpClient, baseUrl)
    private val catalogue = ShikimoriCatalogue(graphQl)
    private val posters = ShikimoriPosters(graphQl)

    private suspend fun List<SearchListItem>.withPosters(catalog: Catalog): List<SearchListItem> {
        val images = posters.forPage(catalog, mapNotNull { it.id })
        if (images.isEmpty()) return this
        return map { item ->
            images[item.id]?.let { image -> item.copy(image = image) } ?: item
        }
    }

    private fun Enum<*>.wireName(): String = name.lowercase()

    private fun MangaKind.isNovel(): Boolean = this == MangaKind.Light_novel || this == MangaKind.Novel

    private fun mediaArguments(
        search: String, page: Int, limit: Int, order: Enum<*>, status: Enum<*>?,
        season: String?, score: Int?, genre: String?, franchise: String?, censored: Boolean,
        myList: AnimeMyListState?, ids: String?, excludeIds: String?,
    ): Map<String, String?> = mapOf(
        "search" to search.takeUnless { it.isBlank() }?.graphQlString(),
        "page" to page.toString(),
        "limit" to limit.toString(),
        "order" to order.wireName(),
        "status" to status?.wireName()?.graphQlString(),
        "season" to season?.graphQlString(),
        "score" to score?.toString(),
        "genre" to genre?.graphQlString(),
        "franchise" to franchise?.graphQlString(),
        "censored" to censored.toString(),
        "mylist" to myList?.wireName()?.graphQlString(),
        "ids" to ids?.graphQlString(),
        "excludeIds" to excludeIds?.graphQlString(),
    )

    suspend fun getCurrentUser() = withContext(Dispatchers.IO) {
        catalogue.currentUser()?.let { return@withContext it }
        val url = "$baseUrl/api/users/whoami"
        httpClient.get(url).body<CurrUserModel?>()
        //null if token is not setup
    }

    suspend fun signOut(token: String) {
        httpClient.post("$baseUrl/api/users/sign_out") { bearerAuth(token) }
    }

    suspend fun getGenres(locale: String = "en") = withContext(Dispatchers.IO) {
        catalogue.genres(locale)?.let { return@withContext it }
        var url = "$baseUrl/api/genres"
        url += "?locale=${locale}"
        httpClient.get(url).body<List<ListGenresItem>>()
    }

    fun titleUrl(type: SearchType, id: Int): String = "$baseUrl/${type.apiPath}/$id"

    fun close() = httpClient.close()

    suspend fun exchangeToken(code: String, isFirst: Boolean): TokenModel = withContext(Dispatchers.IO) {
        val desktop = getCurrentPlatform() == Platform.Desktop
        val clientID = if (desktop) BuildConfig.CLIENT_ID_DESK else BuildConfig.CLIENT_ID
        val clientSecret = if (desktop) BuildConfig.CLIENT_SECRET_DESK else BuildConfig.CLIENT_SECRET
        val redirectUri = if (desktop) BuildConfig.REDIRECT_URI_DESK else BuildConfig.REDIRECT_URI
        httpClient.submitFormWithBinaryData(
            url = "$baseUrl$OAUTH_TOKEN_PATH",
            formData = formData {
                append("grant_type", if (isFirst) "authorization_code" else "refresh_token")
                append("client_id", clientID)
                append("client_secret", clientSecret)
                if (isFirst) {
                    append("code", code)
                    append("redirect_uri", redirectUri)
                } else {
                    append("refresh_token", code)
                }
            },
        ).body<TokenModel>()
    }

    suspend fun searchPeoplePage(
        search: String,
        page: Int,
        limit: Int,
        peopleKind: PeopleKind? = null,
        locale: String = "en"
    ) =
        withContext(Dispatchers.IO) {
            val filter = when (peopleKind) {
                PeopleKind.Seyu -> "isSeyu"
                PeopleKind.Mangaka -> "isMangaka"
                PeopleKind.Producer -> "isProducer"
                null -> null
            }
            val arguments = mapOf("search" to search.graphQlString()) +
                if (filter == null) emptyMap() else mapOf(filter to "true")
            cataloguePage("people", arguments, page, limit, locale) {
                val url = StringBuilder()
                url.apply {
                    append("$baseUrl/api/people/search")
                    append("?search=${search.encodeURLQueryComponent(encodeFull = true)}")
                    if (peopleKind != null) {
                        append("&peopleKind=${peopleKind.name.replaceFirstChar(Char::lowercase)}")
                    }
                    append("&locale=${locale}")
                }
                httpClient.get(url.toString()).body<List<SearchListItem>>().withPosters(Catalog.Person)
            }
        }

    suspend fun searchRanobe(
        search: String = "",
        page: Int = 1,
        limit: Int = 50,
        order: MangaOrder = MangaOrder.Ranked,
        kind: MangaKind? = null,
        status: MangaStatus? = null,
        season: String? = null,
        score: Int? = null,
        genre: String? = null,
        publisher: String? = null,
        franchise: String? = null,
        censored: Boolean = true,
        myList: AnimeMyListState? = null,
        ids: String? = null,
        excludeIds: String? = null,
        locale: String = "en"
    ) = withContext(Dispatchers.IO) {
        if (kind?.isNovel() != false && order != MangaOrder.Volumes && order != MangaOrder.Chapters &&
            page > 0 && limit in 1..50
        ) {
            catalogue.search("mangas", mediaArguments(search, page, limit, order, status, season, score,
                genre, franchise, censored, myList, ids, excludeIds) + mapOf(
                "kind" to (kind?.wireName() ?: ShikimoriCatalogue.NOVELS).graphQlString(),
                "publisher" to publisher?.graphQlString(),
            ), locale)?.let { return@withContext it }
        }
        val url = StringBuilder()
        url.apply {
            append("$baseUrl/api/ranobe")
            append("?page=${page}")
            append("&limit=${limit}")
            append("&order=${order.name.replaceFirstChar(Char::lowercase)}")
            append("&search=${search.encodeURLQueryComponent(encodeFull = true)}")
            if (kind != null) {
                append("&kind=${kind.name.replaceFirstChar(Char::lowercase)}")
            }
            if (status != null) {
                append("&status=${status.name.replaceFirstChar(Char::lowercase)}")
            }
            if (season != null) {
                append("&season=$season")
            }
            if (score != null) {
                append("&score=$score")
            }
            if (genre != null) {
                append("&genre=$genre")
            }
            if (publisher != null) {
                append("&publisher=$publisher")
            }
            if (franchise != null) {
                append("&franchise=$franchise")
            }
            append("&censored=${censored.toString().replaceFirstChar(Char::lowercase)}")
            if (myList != null) {
                append("&mylist=${myList.name.replaceFirstChar(Char::lowercase)}")
            }
            if (ids != null) {
                append("&ids=$ids")
            }
            if (excludeIds != null) {
                append("&excludeIds=$excludeIds")
            }
            append("&locale=${locale}")
        }
        httpClient.get(url.toString()).body<List<SearchListItem>>().withPosters(Catalog.Manga)
    }

    suspend fun searchUser(
        search: String = "",
        limit: Int = 100,
        page: Int = 1,
        locale: String = "en"
    ) =
        withContext(Dispatchers.IO) {
            catalogue.searchUsers(search, page, limit, locale)?.let { return@withContext it }
            val url = StringBuilder()
            url.apply {
                append("$baseUrl/api/users")
                append("?search=${search.encodeURLQueryComponent(encodeFull = true)}")
                append("&limit=$limit")
                append("&page=$page")
                append("&locale=${locale}")
            }
            httpClient.get(url.toString()).body<List<SearchListItem>>()
        }

    suspend fun getHotTopics(limit: Int = 10, locale: String = "en") = withContext(Dispatchers.IO) {
        val url = StringBuilder()
        url.apply {
            append("$baseUrl/api/topics/hot")
            append("?limit=${limit}")
            append("&locale=${locale}")
        }
        httpClient.get(url.toString()).body<List<HotTopics>>()
    }

    internal suspend fun getTopics(
        limit: Int = 30,
        page: Int = 1,
        linkedId: Int? = null,
        forum: ForumType? = null,
        linkedTypes: LinkedTypes? = null,
        locale: String = "en"
    ) = withContext(Dispatchers.IO) {
        val url = StringBuilder()
        url.apply {
            append("$baseUrl/api/topics")
            append("?page=$page")
            append("&limit=$limit")
            if (forum != null)
                append("&forum=${forum.name.replaceFirstChar(Char::lowercase)}")
            if (linkedTypes != null && linkedId != null) {
                append("&linked_type=${linkedTypes.name}")
                append("&linked_id=$linkedId")
            }
            append("&locale=${locale}")
        }
        httpClient.get(url.toString()).body<List<HotTopics>>()
    }

    suspend fun getFranchise(id: String, searchType: SearchType) = withContext(Dispatchers.IO) {
        val url = "$baseUrl/api/${searchType.apiPath}/${id}/franchise"
        val franchise = httpClient.get(url).body<FranchiseModel>()
        val currentId = franchise.currentId ?: id.toIntOrNull()
        val relatedNodes = franchise.nodes.filterNot { it.id == currentId && it.searchType(searchType) == searchType }
        val postersByCatalog = relatedNodes.groupBy { it.searchType(searchType).franchiseCatalog() }
            .mapValues { (catalog, nodes) ->
                if (catalog == null) emptyMap() else posters.forPage(catalog, nodes.mapNotNull { it.id })
            }
        franchise.copy(nodes = franchise.nodes.map { node ->
            val catalog = node.searchType(searchType).franchiseCatalog()
            val poster = postersByCatalog[catalog]?.get(node.id)?.original
            if (poster == null) node else node.copy(imageUrl = poster)
        })
    }

    private fun SearchType.franchiseCatalog(): Catalog? = when (this) {
        SearchType.Anime -> Catalog.Anime
        SearchType.Manga, SearchType.Ranobe -> Catalog.Manga
        else -> null
    }

    suspend fun searchManga(
        search: String = "",
        page: Int = 1,
        limit: Int = 50,
        order: MangaOrder = MangaOrder.Ranked,
        kind: MangaKind? = null,
        status: MangaStatus? = null,
        season: String? = null,
        score: Int? = null,
        genre: String? = null,
        publisher: String? = null,
        franchise: String? = null,
        censored: Boolean = true,
        myList: AnimeMyListState? = null,
        ids: String? = null,
        excludeIds: String? = null,
        locale: String = "en"
    ) = withContext(Dispatchers.IO) {
        if (kind?.isNovel() != true && order != MangaOrder.Volumes && order != MangaOrder.Chapters &&
            page > 0 && limit in 1..50
        ) {
            catalogue.search("mangas", mediaArguments(search, page, limit, order, status, season, score,
                genre, franchise, censored, myList, ids, excludeIds) + mapOf(
                "kind" to (kind?.wireName() ?: ShikimoriCatalogue.BOOKS).graphQlString(),
                "publisher" to publisher?.graphQlString(),
            ), locale)?.let { return@withContext it }
        }
        val url = StringBuilder()
        url.apply {
            append("$baseUrl/api/mangas")
            append("?page=${page}")
            append("&limit=${limit}")
            append("&order=${order.name.replaceFirstChar(Char::lowercase)}")
            append("&search=${search.encodeURLQueryComponent(encodeFull = true)}")
            if (kind != null) {
                append("&kind=${kind.name.replaceFirstChar(Char::lowercase)}")
            }
            if (status != null) {
                append("&status=${status.name.replaceFirstChar(Char::lowercase)}")
            }
            if (season != null) {
                append("&season=$season")
            }
            if (score != null) {
                append("&score=$score")
            }
            if (genre != null) {
                append("&genre=$genre")
            }
            if (publisher != null) {
                append("&publisher=${publisher}")
            }
            if (franchise != null) {
                append("&franchise=$franchise")
            }
            append("&censored=${censored.toString().replaceFirstChar(Char::lowercase)}")
            if (myList != null) {
                append("&mylist=${myList.name.replaceFirstChar(Char::lowercase)}")
            }
            if (ids != null) {
                append("&ids=$ids")
            }
            if (excludeIds != null) {
                append("&excludeIds=$excludeIds")
            }
            append("&locale=${locale}")
        }
        httpClient.get(url.toString()).body<List<SearchListItem>>().withPosters(Catalog.Manga)
    }

    suspend fun searchAnime(
        search: String = "",
        page: Int = 1,
        limit: Int = 50,
        order: AnimeOrder = AnimeOrder.Ranked,
        kind: AnimeKind? = null,
        status: AnimeStatus? = null,
        season: String? = null,
        score: Int? = null,
        duration: AnimeDuration? = null,
        rating: AnimeRating? = null,
        genre: String? = null,
        studio: String? = null,
        franchise: String? = null,
        censored: Boolean = true,
        myList: AnimeMyListState? = null,
        ids: String? = null,
        excludeIds: String? = null,
        locale: String = "en"
    ) = withContext(Dispatchers.IO) {
        if (page > 0 && limit in 1..50) {
            catalogue.search("animes", mediaArguments(search, page, limit, order, status, season, score,
                genre, franchise, censored, myList, ids, excludeIds) + mapOf(
                "kind" to kind?.wireName()?.graphQlString(),
                "duration" to duration?.wireName()?.graphQlString(),
                "rating" to rating?.wireName()?.graphQlString(),
                "studio" to studio?.graphQlString(),
            ), locale)?.let { return@withContext it }
        }
        val url = StringBuilder()
        url.apply {
            append("$baseUrl/api/animes")
            append("?page=${page}")
            append("&limit=${limit}")
            append("&order=${order.name.replaceFirstChar(Char::lowercase)}")
            append("&search=${search.encodeURLQueryComponent(encodeFull = true)}")
            if (kind != null) {
                append("&kind=${kind.name.replaceFirstChar(Char::lowercase)}")
            }
            if (status != null) {
                append("&status=${status.name.replaceFirstChar(Char::lowercase)}")
            }
            if (season != null) {
                append("&season=$season")
            }
            if (score != null) {
                append("&score=$score")
            }
            if (genre != null) {
                append("&genre=$genre")
            }
            if (franchise != null) {
                append("&franchise=$franchise")
            }
            append("&censored=${censored.toString().replaceFirstChar(Char::lowercase)}")
            if (myList != null) {
                append("&mylist=${myList.name.replaceFirstChar(Char::lowercase)}")
            }
            if (duration != null) {
                append("&duration=${duration.name.replaceFirstChar(Char::lowercase)}")
            }
            if (rating != null) {
                append("&rating=${rating.name.replaceFirstChar(Char::lowercase)}")
            }
            if (studio != null) {
                append("&studio=$studio")
            }
            if (ids != null) {
                append("&ids=$ids")
            }
            if (excludeIds != null) {
                append("&excludeIds=$excludeIds")
            }
            append("&locale=${locale}")
        }

        httpClient.get(url.toString()).body<List<SearchListItem>>().withPosters(Catalog.Anime)
    }

    suspend fun searchCharactersPage(search: String, page: Int, limit: Int, locale: String) =
        withContext(Dispatchers.IO) {
            cataloguePage("characters", mapOf("search" to search.graphQlString()), page, limit, locale) {
                val url = "$baseUrl/api/characters/search"
                httpClient.get(url) {
                    parameter("search", search)
                    parameter("locale", locale)
                }.body<List<SearchListItem>>().withPosters(Catalog.Character)
            }
        }

    private suspend fun cataloguePage(
        collection: String,
        arguments: Map<String, String?>,
        page: Int,
        limit: Int,
        locale: String,
        firstPageFallback: suspend () -> List<SearchListItem>,
    ): SearchPage {
        val items = catalogue.search(
            collection,
            arguments + mapOf("page" to page.toString(), "limit" to limit.toString()),
            locale,
        )
        if (items != null) return SearchPage(items, hasMore = items.size == limit)
        // The REST search returns an unpaged result set and cannot continue a GraphQL search.
        check(page == 1) { "Shikimori GraphQL $collection page $page failed" }
        return SearchPage(firstPageFallback(), hasMore = false)
    }

    suspend fun getAnimeById(id: String, locale: String = "en") = withContext(Dispatchers.IO) {
        catalogue.anime(id, locale)?.let { return@withContext it }
        val url = "$baseUrl/api/animes/$id?locale=$locale"
        val title = httpClient.get(url).body<AnimeObject>()
        posters.forDetail(Catalog.Anime, title.id)?.let { title.copy(image = it) } ?: title
    }

    suspend fun getRolesById(id: String, contentType: SearchType, locale: String = "en") =
        withContext(Dispatchers.IO) {
            val catalog = when (contentType) {
                SearchType.Anime -> Catalog.Anime
                SearchType.Manga, SearchType.Ranobe -> Catalog.Manga
                else -> null
            }
            if (catalog != null) catalogue.roles(catalog, id, locale)?.let { return@withContext it }
            val url = "$baseUrl/api/${contentType.apiPath}/$id/roles?locale=$locale"
            val roles = httpClient.get(url).body<List<RolesClass>>()
            val images = posters.forPage(Catalog.Character, roles.mapNotNull { it.character?.id })
            roles.map { role ->
                val character = role.character
                val image = images[character?.id]
                if (character == null || image == null) role else role.copy(character = character.copy(image = image))
            }
        }

    suspend fun getMangaById(id: String, locale: String = "en") = withContext(Dispatchers.IO) {
        catalogue.manga(id, locale)?.let { return@withContext it }
        val url = "$baseUrl/api/mangas/$id?locale=$locale"
        val title = httpClient.get(url).body<MangaObject>()
        posters.forDetail(Catalog.Manga, title.id)?.let { title.copy(image = it) } ?: title
    }

    suspend fun getRanobeById(id: String, locale: String = "en") = withContext(Dispatchers.IO) {
        catalogue.ranobe(id, locale)?.let { return@withContext it }
        val url = "$baseUrl/api/ranobe/$id?locale=$locale"
        val title = httpClient.get(url).body<RanobeObject>()
        posters.forDetail(Catalog.Manga, title.id)?.let { title.copy(image = it) } ?: title
    }

    suspend fun getPeopleById(id: String, locale: String = "en") = withContext(Dispatchers.IO) {
        val url = "$baseUrl/api/people/$id?locale=$locale"
        coroutineScope {
            val graph = async { catalogue.person(id, locale) }
            val person = httpClient.get(url).body<PeopleObject>()
            val animeImages = async { posters.forPage(Catalog.Anime, person.works.mapNotNull { it.anime?.id }) }
            val mangaImages = async { posters.forPage(Catalog.Manga, person.works.mapNotNull { it.manga?.id }) }
            val current = graph.await()
            val enriched = if (current == null) person else {
                person.copy(
                    name = current.name ?: person.name,
                    russian = current.russian ?: person.russian,
                    image = current.image?.takeIf { it.original != null } ?: person.image,
                    japanese = current.japanese ?: person.japanese,
                    website = current.website ?: person.website,
                    birthOn = current.birthOn ?: person.birthOn,
                    deceasedOn = current.deceasedOn ?: person.deceasedOn,
                    topicId = current.topicId ?: person.topicId,
                    producer = current.producer ?: person.producer,
                    mangaka = current.mangaka ?: person.mangaka,
                    seyu = current.seyu ?: person.seyu,
                    updatedAt = current.updatedAt ?: person.updatedAt,
                    birthday = current.birthOn ?: person.birthday,
                )
            }
            val anime = animeImages.await()
            val manga = mangaImages.await()
            enriched.copy(works = enriched.works.map { work ->
                work.copy(
                    anime = work.anime?.let { entry ->
                        anime[entry.id]?.let { entry.copy(image = it) } ?: entry
                    },
                    manga = work.manga?.let { entry ->
                        manga[entry.id]?.let { entry.copy(image = it) } ?: entry
                    },
                )
            })
        }
    }

    suspend fun getUserById(id: String, isNickname: Boolean = true, locale: String = "en") =
        withContext(Dispatchers.IO) {
            val url = StringBuilder()
            url.apply {
                append("$baseUrl/api/users/$id")
                append("?locale=$locale")
                if (isNickname) {
                    append("&is_nickname=1")
                }
            }
            httpClient.get(url.toString()).body<UserObject>()
        }

    internal suspend fun getCalendar(locale: String = "en") = withContext(Dispatchers.IO) {
        val url = "$baseUrl/api/calendar?locale=$locale"
        val entries = httpClient.get(url).body<List<CalendarModel>>()
        val images = posters.forPage(Catalog.Anime, entries.mapNotNull { it.anime?.id })
        entries.map { entry ->
            val anime = entry.anime
            val image = images[anime?.id]
            if (anime == null || image == null) entry else entry.copy(anime = anime.copy(image = image))
        }
    }

    suspend fun getHistory(
        id: String,
        page: Int = 1,
        limit: Int = 100,
        targetId: String = "",
        targetType: String = "",
        locale: String = "en"
    ) = withContext(Dispatchers.IO) {
        val url = StringBuilder()
        url.apply {
            append("$baseUrl/api/users/${id}/history")
            append("?page=${page}")
            append("&limit=${limit}")
            if (targetId.isNotEmpty()) {
                append("&target_id=${targetId}")
            }
            if (targetType.isNotEmpty()) {
                append("&target_type=${targetType}")
            }
            append("&locale=${locale}")
        }
        httpClient.get(url.toString()).body<List<HistoryModel>>()
    }

    suspend fun getCharacter(id: String, locale: String = "en") = withContext(Dispatchers.IO) {
        val url = "$baseUrl/api/characters/${id}?locale=$locale"
        coroutineScope {
            val graph = async { catalogue.character(id, locale) }
            val character = httpClient.get(url).body<CharacterModel>()
            graph.await()?.let { current ->
                character.copy(
                    name = current.name ?: character.name,
                    russian = current.russian ?: character.russian,
                    image = current.image?.takeIf { it.original != null } ?: character.image,
                    japanese = current.japanese ?: character.japanese,
                    description = current.description ?: character.description,
                    descriptionHtml = current.descriptionHtml ?: character.descriptionHtml,
                    descriptionSource = current.descriptionSource ?: character.descriptionSource,
                    topicId = current.topicId ?: character.topicId,
                    updatedAt = current.updatedAt ?: character.updatedAt,
                )
            } ?: character
        }
    }

    suspend fun friends(isAdd: Boolean, id: Int, locale: String = "en") =
        withContext(Dispatchers.Main) {
            val url = "$baseUrl/api/friends/${id}?locale=$locale"
            if (isAdd) {
                httpClient.post(url).body<FriendModel>()
            } else {
                httpClient.delete(url).body<FriendModel>()
            }
        }

    suspend fun getFriendList(id: Int, locale: String = "en", limit: Int = 100, page: Int = 1) =
        withContext(Dispatchers.IO) {
            val url = "$baseUrl/api/users/${id}/friends?locale=$locale&limit=$limit&page=$page"
            httpClient.get(url).body<List<User>>()
        }

    suspend fun ignore(isIgnore: Boolean, id: Int, locale: String = "en") =
        withContext(Dispatchers.Main) {
            val url = "$baseUrl/api/v2/users/${id}/ignore?locale=$locale"
            if (isIgnore) {
                httpClient.post(url).body<FriendModel>()
            } else {
                httpClient.delete(url).body<FriendModel>()
            }
        }
}


private val SearchType.apiPath: String
    get() = when (this) {
        SearchType.Anime -> "animes"
        SearchType.Manga -> "mangas"
        SearchType.Ranobe -> "ranobe"
        SearchType.People -> "people"
        SearchType.Users -> "users"
        SearchType.Characters -> "characters"
    }
