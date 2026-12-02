package com.rcl.nextshiki.components.newscomponent.newspage

import com.rcl.nextshiki.domain.news.NewsArticle
import com.rcl.nextshiki.models.topics.HotTopics
import com.rcl.nextshiki.models.topics.Linked
import com.rcl.nextshiki.models.topics.User
import com.rcl.nextshiki.models.topics.toNewsArticle
import com.rcl.nextshiki.models.universal.Image
import kotlinx.serialization.KSerializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

// Keep the saved Decompose route compatible with topics already on the stack.
internal object NewsArticleNavigationSerializer : KSerializer<NewsArticle> {
    private val savedTopic = HotTopics.serializer()
    override val descriptor = savedTopic.descriptor

    override fun deserialize(decoder: Decoder): NewsArticle =
        decoder.decodeSerializableValue(savedTopic).toNewsArticle()

    override fun serialize(encoder: Encoder, value: NewsArticle) {
        encoder.encodeSerializableValue(savedTopic, HotTopics(
            id = value.id,
            topicTitle = value.title,
            htmlBody = value.htmlBody,
            htmlFooter = value.coverHtml,
            createdAt = value.createdAt,
            user = User(nickname = value.authorName, image = Image(x160 = value.authorAvatarUrl)),
            linked = Linked(name = value.relatedTitle),
        ))
    }
}
