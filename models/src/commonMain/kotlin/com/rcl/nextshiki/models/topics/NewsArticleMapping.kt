package com.rcl.nextshiki.models.topics

import com.rcl.nextshiki.domain.news.NewsArticle

fun HotTopics.toNewsArticle(): NewsArticle = NewsArticle(
    id = id,
    title = topicTitle,
    htmlBody = htmlBody,
    coverHtml = htmlFooter,
    createdAt = createdAt,
    authorName = user?.nickname,
    authorAvatarUrl = user?.image?.x160,
    relatedTitle = linked?.name,
)
