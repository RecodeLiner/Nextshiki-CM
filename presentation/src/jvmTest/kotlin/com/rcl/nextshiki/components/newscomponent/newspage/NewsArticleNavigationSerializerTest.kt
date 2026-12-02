package com.rcl.nextshiki.components.newscomponent.newspage

import com.rcl.nextshiki.domain.news.NewsArticle
import com.rcl.nextshiki.models.topics.HotTopics
import com.rcl.nextshiki.models.topics.Linked
import com.rcl.nextshiki.models.topics.User
import com.rcl.nextshiki.models.universal.Image
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json

class NewsArticleNavigationSerializerTest {
    @Test
    fun restoresTheOldTopicPayloadAndKeepsTheArticleFieldsOnRoundTrip() {
        val oldTopic = HotTopics(
            id = 42,
            topicTitle = "News",
            body = "Legacy raw body",
            htmlBody = "<p>Body</p>",
            htmlFooter = "<img src=\"/cover.jpg\">",
            createdAt = "2026-12-02T09:00:00Z",
            user = User(id = 3, nickname = "Author", image = Image(x160 = "/avatar.jpg")),
            linked = Linked(id = 5, name = "Related"),
        )
        val expected = NewsArticle(
            id = 42,
            title = "News",
            htmlBody = "<p>Body</p>",
            coverHtml = "<img src=\"/cover.jpg\">",
            createdAt = "2026-12-02T09:00:00Z",
            authorName = "Author",
            authorAvatarUrl = "/avatar.jpg",
            relatedTitle = "Related",
        )

        val legacy = Json.encodeToString(HotTopics.serializer(), oldTopic)
        val restored = Json.decodeFromString(NewsArticleNavigationSerializer, legacy)
        assertEquals(expected, restored)
        val current = Json.encodeToString(NewsArticleNavigationSerializer, restored)
        assertEquals(expected, Json.decodeFromString(NewsArticleNavigationSerializer, current))
    }
}
