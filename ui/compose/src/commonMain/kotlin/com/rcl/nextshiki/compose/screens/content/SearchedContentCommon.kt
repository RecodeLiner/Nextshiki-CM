package com.rcl.nextshiki.compose.screens.content

import Nextshiki.resources.BuildConfig
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mohamedrejeb.richeditor.annotation.ExperimentalRichTextApi
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material3.RichText
import com.rcl.nextshiki.SharedRes
import com.rcl.nextshiki.common_roles
import com.rcl.nextshiki.components.searchcomponent.searchedelementscreen.TitleLoadState
import com.rcl.nextshiki.compose.labelResource
import com.rcl.nextshiki.compose.LocalAnimatedVisibilityScope
import com.rcl.nextshiki.compose.getLangRes
import com.rcl.nextshiki.compose.screens.rememberUriHandler
import com.rcl.nextshiki.compose.withLocalSharedTransition
import com.rcl.nextshiki.content_franchise
import com.rcl.nextshiki.description_in_object
import com.rcl.nextshiki.home_loading
import com.rcl.nextshiki.models.genres.ListGenresItem
import com.rcl.nextshiki.models.searchobject.CommonSearchInterface
import com.rcl.nextshiki.models.searchobject.ISearchDescriptions
import com.rcl.nextshiki.models.searchobject.ISearchFranchise
import com.rcl.nextshiki.models.searchobject.ISearchParticipation
import com.rcl.nextshiki.models.searchobject.ISearchRoles
import com.rcl.nextshiki.models.searchobject.ISearchScore
import com.rcl.nextshiki.models.searchobject.ISearchStatus
import com.rcl.nextshiki.models.searchobject.SearchCardModel
import com.rcl.nextshiki.domain.search.SearchType
import com.rcl.nextshiki.models.searchobject.anime.AnimeObject
import com.rcl.nextshiki.models.searchobject.manga.MangaObject
import com.rcl.nextshiki.models.searchobject.ranobe.RanobeObject
import com.rcl.nextshiki.models.universal.Image
import com.rcl.nextshiki.people_participation
import com.rcl.nextshiki.score_in_object
import com.rcl.nextshiki.search_retry
import com.rcl.nextshiki.source
import com.rcl.nextshiki.status_anons
import com.rcl.nextshiki.status_discontinued
import com.rcl.nextshiki.status_ongoing
import com.rcl.nextshiki.status_paused
import com.rcl.nextshiki.status_released
import com.rcl.nextshiki.title_load_error
import com.rcl.nextshiki.utils.getValidImageUrl
import com.rcl.nextshiki.compose.stringResource
import kotlinx.coroutines.launch
import com.rcl.nextshiki.compose.resources.Res
import com.rcl.nextshiki.compose.resources.ic_image
import com.rcl.nextshiki.compose.resources.ic_star
import org.jetbrains.compose.resources.vectorResource

@Composable
fun SearchedContentCommon(
    searchType: SearchType,
    language: String,
    data: CommonSearchInterface,
    loadState: TitleLoadState,
    onRetry: () -> Unit,
    navigate: (SearchCardModel, SearchType) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 740.dp
        val expanded = maxWidth >= 1400.dp
        val hasRoomForAside = maxWidth >= 1720.dp
        val asideWidth = if (maxWidth >= 1900.dp) 600.dp else 480.dp
        val gutter = if (expanded) 40.dp else if (maxWidth >= 360.dp) 24.dp else 20.dp
        val relations = remember(data, searchType) { data.relations(searchType) }
        val description = data as? ISearchDescriptions

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = gutter, end = gutter, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item("overview") {
                Row(
                    modifier = Modifier.widthIn(max = 1840.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (wide) 32.dp else 16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    TitlePoster(
                        data, searchType,
                        Modifier.width(if (expanded) 256.dp else if (wide) 200.dp else 92.dp),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        TitleHeading(data, searchType, language, wide, expanded)
                        if (wide) {
                            TitleBody(description, loadState, onRetry, navigate, expanded)
                        }
                    }
                    if (hasRoomForAside && relations.isNotEmpty) {
                        Column(
                            Modifier.width(asideWidth),
                            verticalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            if (relations.characters.isNotEmpty()) {
                                RelatedStrip(stringResource(SharedRes.strings.common_roles), relations.characters, language, navigate)
                            }
                            if (relations.franchise.isNotEmpty()) {
                                RelatedStrip(stringResource(SharedRes.strings.content_franchise), relations.franchise, language, navigate)
                            }
                            if (relations.works.isNotEmpty()) {
                                RelatedStrip(stringResource(SharedRes.strings.people_participation), relations.works, language, navigate)
                            }
                        }
                    }
                }
            }
            if (!wide && (loadState != TitleLoadState.Ready || !description?.descriptionHtml.isNullOrBlank())) {
                item("description") {
                    TitleBody(description, loadState, onRetry, navigate, expanded = false)
                }
            }
            if (!hasRoomForAside && relations.characters.isNotEmpty()) item("characters") {
                RelatedStrip(stringResource(SharedRes.strings.common_roles), relations.characters, language, navigate)
            }
            if (!hasRoomForAside && relations.franchise.isNotEmpty()) item("franchise") {
                RelatedStrip(stringResource(SharedRes.strings.content_franchise), relations.franchise, language, navigate)
            }
            if (!hasRoomForAside && relations.works.isNotEmpty()) item("works") {
                RelatedStrip(stringResource(SharedRes.strings.people_participation), relations.works, language, navigate)
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun TitlePoster(data: CommonSearchInterface, type: SearchType, modifier: Modifier) {
    val url = remember(data.image) { data.image?.let { getValidImageUrl(it, BuildConfig.DOMAIN) } }
    val ratio = if (type == SearchType.Users || type == SearchType.People) 1f else 0.75f
    val shape = MaterialTheme.shapes.large
    withLocalSharedTransition {
        Box(
            modifier.aspectRatio(ratio).sharedBounds(
                rememberSharedContentState("searched_card_${data.id}_image"),
                LocalAnimatedVisibilityScope.current,
                clipInOverlayDuringTransition = OverlayClip(shape),
            ).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(vectorResource(Res.drawable.ic_image), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            if (url != null) AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun TitleHeading(data: CommonSearchInterface, type: SearchType, language: String, wide: Boolean, expanded: Boolean) {
    val name = localizedName(language, data.name, data.russian)
    val alternate = listOfNotNull(data.name, data.russian).firstOrNull { it.isNotBlank() && it != name }
    val status = when ((data as? ISearchStatus)?.status) {
        "released" -> SharedRes.strings.status_released
        "anons" -> SharedRes.strings.status_anons
        "ongoing" -> SharedRes.strings.status_ongoing
        "paused" -> SharedRes.strings.status_paused
        "discontinued" -> SharedRes.strings.status_discontinued
        else -> null
    }
    val score = (data as? ISearchScore)?.score?.takeIf { (it.toFloatOrNull() ?: 0f) > 0f }
    val year = when (data) {
        is AnimeObject -> data.airedOn
        is MangaObject -> data.airedOn
        is RanobeObject -> data.airedOn
        else -> null
    }?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }
    val genres = when (data) {
        is AnimeObject -> data.genres
        is MangaObject -> data.genres
        is RanobeObject -> data.genres
        else -> emptyList()
    }
    val colors = MaterialTheme.colorScheme
    SelectionContainer {
        Column(Modifier.widthIn(max = 820.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            withLocalSharedTransition {
                Text(
                    text = name.ifBlank { stringResource(type.labelResource) },
                    style = when {
                        expanded -> MaterialTheme.typography.displaySmall
                        wide -> MaterialTheme.typography.headlineLarge
                        else -> MaterialTheme.typography.headlineSmall
                    },
                    modifier = Modifier.semantics { heading() }.sharedBounds(
                        rememberSharedContentState("searched_card_${data.id}_name"),
                        LocalAnimatedVisibilityScope.current,
                    ),
                )
            }
            if (alternate != null) Text(alternate, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            if (year != null || status != null || score != null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (year != null) Text(year, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                    if (status != null) Text(stringResource(status), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                    if (score != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(vectorResource(Res.drawable.ic_star), stringResource(SharedRes.strings.score_in_object), Modifier.size(16.dp), tint = colors.primary)
                            Text("$score / 10", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                        }
                    }
                }
            }
            if (genres.isNotEmpty()) GenreLabels(genres, language)
        }
    }
}

@Composable
private fun GenreLabels(genres: List<ListGenresItem>, language: String) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        genres.forEach { genre ->
            val name = localizedName(language, genre.name, genre.russian)
            if (name.isNotBlank()) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainer) {
                    Text(name, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun TitleBody(
    data: ISearchDescriptions?,
    loadState: TitleLoadState,
    retry: () -> Unit,
    navigate: (SearchCardModel, SearchType) -> Unit,
    expanded: Boolean,
) {
    when (loadState) {
        TitleLoadState.Loading -> {
            val label = stringResource(SharedRes.strings.home_loading)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(Modifier.width(120.dp))
            }
        }
        TitleLoadState.Failed -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(SharedRes.strings.title_load_error))
            TextButton(onClick = retry) { Text(stringResource(SharedRes.strings.search_retry)) }
        }
        TitleLoadState.Ready -> {
            val html = data?.descriptionHtml
            if (!html.isNullOrBlank()) {
                TitleDescription(html, data.descriptionSource, expanded, navigate)
            }
        }
    }
}

@OptIn(ExperimentalRichTextApi::class)
@Composable
private fun TitleDescription(html: String, source: String?, expanded: Boolean, navigate: (SearchCardModel, SearchType) -> Unit) {
    val richText = rememberRichTextState()
    val uriHandler = rememberUriHandler(navigate)
    val colors = MaterialTheme.colorScheme
    val body = MaterialTheme.typography.bodyLarge
    LaunchedEffect(richText, html) { richText.setHtml(html) }
    LaunchedEffect(richText, colors.primary) { richText.config.linkColor = colors.primary }
    SelectionContainer {
        Column(Modifier.widthIn(max = 820.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HorizontalDivider(color = colors.outlineVariant)
            Text(
                stringResource(SharedRes.strings.description_in_object),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                RichText(
                    modifier = Modifier.fillMaxWidth(),
                    style = if (expanded) body.copy(color = colors.onSurface, fontSize = 18.sp, lineHeight = 28.sp)
                    else body.copy(color = colors.onSurface),
                    state = richText,
                )
            }
            if (!source.isNullOrBlank()) {
                Text(
                    "${stringResource(SharedRes.strings.source)}: $source",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RelatedStrip(
    title: String,
    entries: List<SearchCardModel>,
    language: String,
    navigate: (SearchCardModel, SearchType) -> Unit,
) {
    val row = rememberLazyListState()
    val scope = rememberCoroutineScope()
    Column(Modifier.widthIn(max = 1440.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        LazyRow(
            state = row,
            modifier = Modifier.fillMaxWidth().draggable(
                orientation = Orientation.Horizontal,
                state = rememberDraggableState { delta -> scope.launch { row.scrollBy(-delta) } },
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(entries, key = { "${it.searchType}:${it.id}" }) { item ->
                val url = remember(item.image) { getValidImageUrl(item.image, BuildConfig.DOMAIN) }
                Card(
                    onClick = { navigate(item, item.searchType) },
                    modifier = Modifier.width(108.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(0.82f).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(vectorResource(Res.drawable.ic_image), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (url != null) AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                    Text(
                        localizedName(language, item.english, item.russian).ifBlank { stringResource(item.searchType.labelResource) },
                        Modifier.padding(8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        minLines = 2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun localizedName(language: String, original: String?, translation: String?): String {
    val fallback = original.orEmpty().ifBlank { translation.orEmpty() }
    return getLangRes(language, russian = translation.orEmpty().ifBlank { fallback }, english = fallback)
}

private data class TitleRelations(
    val characters: List<SearchCardModel>,
    val franchise: List<SearchCardModel>,
    val works: List<SearchCardModel>,
) {
    val isNotEmpty: Boolean get() = characters.isNotEmpty() || franchise.isNotEmpty() || works.isNotEmpty()
}

private fun CommonSearchInterface.relations(type: SearchType): TitleRelations {
    val characters = (this as? ISearchRoles)?.rolesList.orEmpty().mapNotNull { role ->
        if (role.roles.none { it == "Main" || it == "Supporting" }) return@mapNotNull null
        val character = role.character ?: return@mapNotNull null
        SearchCardModel(
            id = character.id ?: return@mapNotNull null,
            image = character.image ?: Image(),
            english = character.name,
            russian = character.russian,
            searchType = SearchType.Characters,
        )
    }.distinctBy { it.id }
    val franchise = (this as? ISearchFranchise)?.franchiseModel?.nodes.orEmpty().mapNotNull { node ->
        val nodeId = node.id ?: return@mapNotNull null
        val nodeType = node.searchType(type)
        if (nodeId == id && nodeType == type) return@mapNotNull null
        SearchCardModel(id = nodeId, image = Image(original = node.imageUrl), english = node.name, searchType = nodeType)
    }.distinctBy { it.searchType to it.id }
    val works = (this as? ISearchParticipation)?.works.orEmpty().mapNotNull { work ->
        val anime = work.anime?.takeIf { it.id != null }
        val model = anime ?: work.manga ?: return@mapNotNull null
        val workType = if (anime != null) SearchType.Anime else SearchType.Manga
        SearchCardModel(
            id = model.id ?: return@mapNotNull null,
            image = model.image ?: Image(),
            english = model.name,
            russian = model.russian,
            searchType = workType,
        )
    }.distinctBy { it.searchType to it.id }
    return TitleRelations(characters, franchise, works)
}
