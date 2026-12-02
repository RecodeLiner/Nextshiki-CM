package com.rcl.nextshiki.di

import com.rcl.nextshiki.models.universal.Image
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement

internal class ShikimoriPosters(private val graphQl: ShikimoriGraphQl) {
    enum class Catalog(val field: String, val idsType: String) {
        Anime("animes", "String!"),
        Manga("mangas", "String!"),
        Character("characters", "String!"),
        Person("people", "[ID!]!")
    }

    suspend fun forPage(catalog: Catalog, ids: List<Int>): Map<Int, Image> = buildMap {
        for (batch in ids.distinct().chunked(50)) {
            for (entry in fetch(catalog, batch)) {
                val id = entry.id.toIntOrNull() ?: continue
                val poster = entry.poster ?: continue
                put(id, Image(original = poster.previewUrl, preview = poster.previewUrl))
            }
        }
    }

    suspend fun forDetail(catalog: Catalog, id: Int?): Image? = id?.let {
        val entries = fetch(catalog, listOf(id))
        entries.firstOrNull { it.id.toIntOrNull() == id }?.poster?.let { poster ->
            Image(original = poster.mainUrl, preview = poster.previewUrl)
        }
    }

    private suspend fun fetch(catalog: Catalog, entryIds: List<Int>): List<Entry> {
        val idsValue = when (catalog) {
            Catalog.Anime, Catalog.Manga, Catalog.Character -> JsonPrimitive(entryIds.joinToString(","))
            Catalog.Person -> JsonArray(entryIds.map { JsonPrimitive(it.toString()) })
        }
        val query = """
            query NextshikiPosters(${'$'}ids: ${catalog.idsType}) {
              entries: ${catalog.field}(ids: ${'$'}ids, limit: ${entryIds.size}) {
                id
                poster { mainUrl previewUrl }
              }
            }
        """.trimIndent()

        return graphQl.query("posters (${catalog.field})", query, JsonObject(mapOf("ids" to idsValue))) { data ->
            data["entries"]?.let { graphQl.json.decodeFromJsonElement<List<Entry>>(it) }
        }.orEmpty()
    }

    @Serializable
    private data class Entry(val id: String, val poster: Poster? = null)

    @Serializable
    private data class Poster(val mainUrl: String, val previewUrl: String)
}
