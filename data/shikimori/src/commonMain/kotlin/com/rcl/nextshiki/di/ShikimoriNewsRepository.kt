package com.rcl.nextshiki.di

import Nextshiki.resources.BuildConfig.DOMAIN
import com.rcl.nextshiki.domain.news.NewsArticle
import com.rcl.nextshiki.domain.news.NewsRepository
import com.rcl.nextshiki.domain.news.UpcomingEpisode
import com.rcl.nextshiki.models.topics.ForumType
import com.rcl.nextshiki.models.topics.toNewsArticle
import com.rcl.nextshiki.utils.getValidUrlByLink
import kotlin.time.Instant

class ShikimoriNewsRepository(private val repository: KtorRepository) : NewsRepository {
    override val newsUrl: String = "$DOMAIN/forum/news"

    override fun articleUrl(id: Int?): String = id?.let { "$newsUrl/$it" } ?: newsUrl

    override suspend fun headlines(): List<NewsArticle> =
        repository.getTopics(forum = ForumType.News).map { it.toNewsArticle() }

    override suspend fun upcomingEpisodes(): List<UpcomingEpisode> =
        repository.getCalendar().mapNotNull { entry ->
            val anime = entry.anime ?: return@mapNotNull null
            val id = anime.id ?: return@mapNotNull null
            val name = anime.name ?: anime.russian ?: return@mapNotNull null
            val airTime = entry.nextEpisodeAt ?: return@mapNotNull null
            val release = Instant.parseOrNull(airTime) ?: return@mapNotNull null
            UpcomingEpisode(
                id = id,
                name = name,
                russian = anime.russian ?: name,
                imageLink = anime.image?.preview?.let { getValidUrlByLink(it, DOMAIN) }.orEmpty(),
                nextEpisodeAt = release,
                releaseDate = airTime.substringBefore('T'),
            )
        }.distinctBy { it.id }
}
