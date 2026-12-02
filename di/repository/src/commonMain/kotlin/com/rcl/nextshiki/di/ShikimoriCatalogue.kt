package com.rcl.nextshiki.di

import com.rcl.nextshiki.di.ShikimoriPosters.Catalog
import com.rcl.nextshiki.models.currentuser.CurrUserModel
import com.rcl.nextshiki.models.genres.ListGenresItem
import com.rcl.nextshiki.models.searchobject.RolesClass
import com.rcl.nextshiki.models.searchobject.SearchListItem
import com.rcl.nextshiki.models.searchobject.anime.AnimeObject
import com.rcl.nextshiki.models.searchobject.characters.CharacterModel
import com.rcl.nextshiki.models.searchobject.manga.MangaObject
import com.rcl.nextshiki.models.searchobject.people.PeopleObject
import com.rcl.nextshiki.models.searchobject.ranobe.RanobeObject
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal fun String.graphQlString(): String = JsonPrimitive(this).toString()

internal class ShikimoriCatalogue(private val graphQl: ShikimoriGraphQl) {
    suspend fun search(collection: String, arguments: Map<String, String?>, locale: String): List<SearchListItem>? {
        val fields = when (collection) {
            "animes" -> mediaListFields
            "mangas" -> "$mediaListFields volumes chapters"
            "users" -> "id nickname url avatar: avatarUrl"
            else -> "$entryFields poster { previewUrl }"
        }
        val filter = arguments.entries.mapNotNull { (name, value) -> value?.let { "$name: $it" } }
            .joinToString(", ", "(", ")")
        return graphQl.query("search $collection", "query NextshikiSearch { entries: $collection$filter { $fields } }", locale = locale) { data ->
            data["entries"]?.jsonArray?.map { entry ->
                graphQl.json.decodeFromJsonElement<SearchListItem>(entry.jsonObject.asModel())
            }
        }
    }

    suspend fun searchUsers(search: String, page: Int, limit: Int, locale: String): List<SearchListItem>? {
        if (page < 1 || limit !in 1..100) return null
        fun arguments(graphPage: Int, graphLimit: Int) = mapOf(
            "search" to search.graphQlString(), "page" to graphPage.toString(), "limit" to graphLimit.toString(),
        )
        if (limit <= 50) return search("users", arguments(page, limit), locale)
        val offset = (page - 1L) * limit
        var graphPage = (offset / 50 + 1).takeIf { it < Int.MAX_VALUE - 3 }?.toInt() ?: return null
        var skip = (offset % 50).toInt()
        val users = mutableListOf<SearchListItem>()
        while (users.size < limit) {
            val entries = search("users", arguments(graphPage++, 50), locale) ?: return null
            users += entries.drop(skip).take(limit - users.size)
            if (entries.size < 50) break
            skip = 0
        }
        return users
    }

    suspend fun genres(locale: String): List<ListGenresItem>? =
        graphQl.query("genres", """
            query NextshikiGenres {
              anime: genres(entryType: Anime) { $genreFields }
              manga: genres(entryType: Manga) { $genreFields }
            }
        """.trimIndent(), locale = locale) { data ->
            val anime = data["anime"] as? JsonArray ?: return@query null
            val manga = data["manga"] as? JsonArray ?: return@query null
            (anime + manga).map { graphQl.json.decodeFromJsonElement<ListGenresItem>(it) }
        }

    suspend fun currentUser(): CurrUserModel? =
        graphQl.query("current user", """
            query NextshikiCurrentUser { currentUser { id nickname url avatar: avatarUrl last_online_at: lastOnlineAt } }
        """.trimIndent()) { data ->
            (data["currentUser"] as? JsonObject)?.let { graphQl.json.decodeFromJsonElement<CurrUserModel>(it.asModel()) }
        }

    suspend fun anime(id: String, locale: String): AnimeObject? = entry(Catalog.Anime, id, locale, """
        $mediaFields
        episodes episodes_aired: episodesAired rating duration next_episode_at: nextEpisodeAt fansubbers fandubbers
        studios { id name image: imageUrl }
        videos { id url image_url: imageUrl player_url: playerUrl name kind }
        screenshots { original: originalUrl preview: x166Url }
    """)

    suspend fun manga(id: String, locale: String): MangaObject? = entry(Catalog.Manga, id, locale, bookFields, BOOKS)
    suspend fun ranobe(id: String, locale: String): RanobeObject? = entry(Catalog.Manga, id, locale, bookFields, NOVELS)

    suspend fun person(id: String, locale: String): PeopleObject? = entry(Catalog.Person, id, locale, """
        $entryFields poster { mainUrl previewUrl } japanese website updated_at: updatedAt
        birth_on: birthOn { day month year } deceased_on: deceasedOn { day month year }
        producer: isProducer mangaka: isMangaka seyu: isSeyu topic { id }
    """)

    suspend fun character(id: String, locale: String): CharacterModel? = entry(Catalog.Character, id, locale, """
        $entryFields poster { mainUrl previewUrl } japanese updated_at: updatedAt
        description description_html: descriptionHtml description_source: descriptionSource topic { id }
    """)

    suspend fun roles(catalog: Catalog, id: String, locale: String): List<RolesClass>? {
        val document = document(catalog, id, """
            characterRoles { roles: rolesEn roles_russian: rolesRu character { $entryFields poster { previewUrl } } }
            personRoles { roles: rolesEn roles_russian: rolesRu person { $entryFields poster { previewUrl } } }
        """) ?: return null
        return graphQl.query("roles", document, locale = locale) { data ->
            val title = (data["entries"] as? JsonArray)?.firstOrNull()?.jsonObject ?: return@query null
            val characters = title["characterRoles"] as? JsonArray ?: return@query null
            val people = title["personRoles"] as? JsonArray ?: return@query null
            (characters + people).map { item ->
                graphQl.json.decodeFromJsonElement<RolesClass>(buildJsonObject {
                    for ((key, value) in item.jsonObject) {
                        put(key, if (value is JsonObject) value.asModel() else value)
                    }
                    if ("character" !in item.jsonObject) put("character", JsonNull)
                    if ("person" !in item.jsonObject) put("person", JsonNull)
                })
            }
        }

    }

    private suspend inline fun <reified T> entry(catalog: Catalog, id: String, locale: String, fields: String, kind: String? = null): T? {
        val document = document(catalog, id, fields, kind) ?: return null
        return graphQl.query("details ${catalog.field}", document, locale = locale) { data ->
            val result = (data["entries"] as? JsonArray)?.singleOrNull() as? JsonObject ?: return@query null
            graphQl.json.decodeFromJsonElement<T>(result.asModel())
        }
    }

    private fun document(catalog: Catalog, id: String, fields: String, kind: String? = null): String? {
        val numericId = id.toIntOrNull() ?: return null
        val ids = if (catalog == Catalog.Person || catalog == Catalog.Character) "[\"$numericId\"]" else "\"$numericId\""
        val kindFilter = kind?.let { ", kind: ${it.graphQlString()}" }.orEmpty()
        return "query NextshikiDetails { entries: ${catalog.field}(ids: $ids, limit: 1$kindFilter) { $fields } }"
    }

    private fun JsonObject.asModel(): JsonObject = buildJsonObject {
        for ((key, value) in this@asModel) {
            when (key) {
                "poster" -> if (value is JsonObject) {
                    put("image", buildJsonObject {
                        (value["mainUrl"] ?: value["previewUrl"])?.let { put("original", it) }
                        value["previewUrl"]?.let { put("preview", it) }
                    })
                }
                "avatar" -> {
                    put("avatar", value)
                    put("image", buildJsonObject { put("original", value) })
                }
                "score" -> if (value != JsonNull) put(key, JsonPrimitive(value.jsonPrimitive.content))
                "aired_on", "released_on" -> (value as? JsonObject)?.get("date")?.let { put(key, it) }
                "english", "japaneseNames" -> put(
                    if (key == "japaneseNames") "japanese" else key,
                    JsonArray(listOfNotNull(value.takeUnless { it == JsonNull })),
                )
                "topic" -> (value as? JsonObject)?.get("id")?.let { put("topic_id", it) }
                "rates_scores_stats" -> put(key, JsonArray(value.jsonArray.map { row ->
                    JsonObject(row.jsonObject + ("name" to JsonPrimitive(row.jsonObject.getValue("name").jsonPrimitive.content)))
                }))
                "licensors", "genres" -> if (value != JsonNull) put(key, value)
                else -> put(key, value)
            }
        }
    }

    companion object {
        const val BOOKS = "!light_novel,!novel"
        const val NOVELS = "light_novel,novel"
        private const val entryFields = "id name russian url"
        private const val genreFields = "id name russian kind entry_type: entryType"
        private const val mediaListFields = "$entryFields kind status score aired_on: airedOn { date } " +
            "released_on: releasedOn { date } poster { previewUrl }"
        private const val mediaFields = """
            $entryFields kind status score aired_on: airedOn { date } released_on: releasedOn { date }
            poster { mainUrl previewUrl } english japaneseNames: japanese synonyms license_name_ru: licenseNameRu
            description description_html: descriptionHtml description_source: descriptionSource franchise
            updated_at: updatedAt myanimelist_id: malId topic { id } licensors
            genres { $genreFields }
            user_rate: userRate { id score status text episodes chapters volumes rewatches created_at: createdAt updated_at: updatedAt }
            rates_scores_stats: scoresStats { name: score value: count }
            rates_statuses_stats: statusesStats { name: status value: count }
        """
        private const val bookFields = "$mediaFields chapters volumes publishers { id name }"
    }
}
