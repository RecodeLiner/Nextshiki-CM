package com.rcl.nextshiki.domain.news

import kotlin.time.Instant

interface NewsRepository {
    val newsUrl: String
    fun articleUrl(id: Int?): String
    suspend fun headlines(): List<NewsArticle>
    suspend fun upcomingEpisodes(): List<UpcomingEpisode>
}

data class NewsArticle(
    val id: Int?,
    val title: String?,
    val htmlBody: String?,
    val coverHtml: String?,
    val createdAt: String?,
    val authorName: String?,
    val authorAvatarUrl: String?,
    val relatedTitle: String?,
)

data class UpcomingEpisode(
    val id: Int,
    val name: String,
    val russian: String,
    val imageLink: String,
    val nextEpisodeAt: Instant,
    val releaseDate: String,
)
