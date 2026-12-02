package com.rcl.nextshiki.compose.screens

import Nextshiki.resources.BuildConfig
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mohamedrejeb.richeditor.annotation.ExperimentalRichTextApi
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material3.RichText
import com.rcl.nextshiki.SharedRes
import com.rcl.nextshiki.components.newscomponent.newspage.NewsPageComponent
import com.rcl.nextshiki.compose.LocalAnimatedVisibilityScope
import com.rcl.nextshiki.compose.withLocalSharedTransition
import com.rcl.nextshiki.main_news
import com.rcl.nextshiki.models.searchobject.SearchCardModel
import com.rcl.nextshiki.models.searchobject.SearchType
import com.rcl.nextshiki.models.topics.HotTopics
import com.rcl.nextshiki.home_calendar_close
import com.rcl.nextshiki.news_back
import com.rcl.nextshiki.news_linked
import com.rcl.nextshiki.utils.extractLink
import com.rcl.nextshiki.utils.getValidUrlByLink
import com.rcl.nextshiki.compose.stringResource
import com.rcl.nextshiki.compose.resources.Res
import com.rcl.nextshiki.compose.resources.ic_arrow_back
import com.rcl.nextshiki.compose.resources.ic_close
import org.jetbrains.compose.resources.vectorResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsPageScreen(component: NewsPageComponent, closePane: Boolean = false) {
    val topic = component.topic
    val cover = remember(topic.htmlFooter) { extractLink(topic.htmlFooter, BuildConfig.DOMAIN) }
    val related = topic.linked?.name
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val scrollState = rememberScrollState()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 940.dp
        val expanded = maxWidth >= 1440.dp
        val gutter = when {
            expanded -> 40.dp
            maxWidth >= 360.dp -> 24.dp
            else -> 20.dp
        }
        val showAside = wide && (cover != null || related != null)
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            contentWindowInsets = WindowInsets(0),
            topBar = {
                TopAppBar(
                    windowInsets = WindowInsets(0),
                    scrollBehavior = scrollBehavior,
                    title = { Text(stringResource(SharedRes.strings.main_news)) },
                    navigationIcon = {
                        IconButton(
                            onClick = component::navBack,
                            modifier = Modifier.padding(start = gutter - 16.dp),
                        ) {
                            Icon(
                                if (closePane) vectorResource(Res.drawable.ic_close) else vectorResource(Res.drawable.ic_arrow_back),
                                stringResource(if (closePane) SharedRes.strings.home_calendar_close else SharedRes.strings.news_back),
                            )
                        }
                    },
                )
            },
        ) { insets ->
            Column(
                Modifier.fillMaxSize().padding(insets).verticalScroll(scrollState)
                    .padding(start = gutter, end = gutter, top = if (wide) 32.dp else 20.dp, bottom = 40.dp),
            ) {
                if (showAside) {
                    Row(
                        modifier = Modifier.widthIn(max = 1360.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (expanded) 48.dp else 32.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                            ArticleHeading(topic, wide = true)
                            if (!topic.htmlBody.isNullOrBlank()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                ArticleBody(topic.htmlBody, component::navigateTo, wide = true)
                            }
                        }
                        Column(
                            Modifier.width(if (expanded) 464.dp else 320.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (cover != null) ArticleCover(topic.id, cover)
                            if (related != null) RelatedTitle(related)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        ArticleHeading(topic, wide = wide)
                        if (cover != null) ArticleCover(topic.id, cover)
                        ArticleBody(topic.htmlBody, component::navigateTo, wide = wide)
                        if (related != null) RelatedTitle(related)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ArticleHeading(topic: HotTopics, wide: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        withLocalSharedTransition {
            Text(
                text = topic.topicTitle ?: stringResource(SharedRes.strings.main_news),
                style = if (wide) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }.sharedBounds(
                    rememberSharedContentState("${topic.id} news title"),
                    LocalAnimatedVisibilityScope.current,
                ),
            )
        }
        val author = topic.user?.nickname
        val date = topic.createdAt?.substringBefore('T')
        if (author != null || date != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                topic.user?.image?.x160?.let { avatar ->
                    AsyncImage(
                        model = avatar,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(36.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    )
                }
                Column {
                    if (author != null) {
                        withLocalSharedTransition {
                            Text(
                                author,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.sharedBounds(
                                    rememberSharedContentState("${topic.id} news source nickname"),
                                    LocalAnimatedVisibilityScope.current,
                                ),
                            )
                        }
                    }
                    if (date != null) {
                        Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ArticleCover(id: Int?, url: String) {
    val shape = MaterialTheme.shapes.large
    withLocalSharedTransition {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).sharedBounds(
                rememberSharedContentState("$id news image"),
                LocalAnimatedVisibilityScope.current,
                clipInOverlayDuringTransition = OverlayClip(shape),
            ).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerLow),
        )
    }
}

@Composable
private fun RelatedTitle(title: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(SharedRes.strings.news_linked),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@OptIn(ExperimentalRichTextApi::class)
@Composable
private fun ArticleBody(html: String?, navigate: (SearchCardModel, SearchType) -> Unit, wide: Boolean = false) {
    if (html.isNullOrBlank()) return
    val state = rememberRichTextState()
    val links = rememberUriHandler(navigate)
    val colors = MaterialTheme.colorScheme
    val body = MaterialTheme.typography.bodyLarge
    LaunchedEffect(state, html) { state.setHtml(html) }
    LaunchedEffect(state, colors.primary) { state.config.linkColor = colors.primary }
    CompositionLocalProvider(LocalUriHandler provides links) {
        RichText(
            modifier = Modifier.fillMaxWidth(),
            style = if (wide) body.copy(color = colors.onSurface, fontSize = 18.sp, lineHeight = 28.sp)
            else body.copy(color = colors.onSurface),
            state = state,
        )
    }
}

@Composable
fun rememberUriHandler(navigateTo: (SearchCardModel, SearchType) -> Unit): UriHandler = remember(navigateTo) {
    object : UriHandler {
        override fun openUri(uri: String) {
            val segments = getValidUrlByLink(uri, BuildConfig.DOMAIN).split('/')
            val type = when (segments.getOrNull(3)) {
                "animes" -> SearchType.Anime
                "mangas" -> SearchType.Manga
                "ranobe" -> SearchType.Ranobe
                "people" -> SearchType.People
                "users" -> SearchType.Users
                "characters" -> SearchType.Characters
                else -> return
            }
            val id = segments.getOrNull(4)?.substringBefore('-')?.toIntOrNull() ?: return
            navigateTo(SearchCardModel(id = id, searchType = type), type)
        }
    }
}
