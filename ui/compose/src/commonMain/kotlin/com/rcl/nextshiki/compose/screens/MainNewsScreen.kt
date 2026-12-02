package com.rcl.nextshiki.compose.screens

import Nextshiki.resources.BuildConfig
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rcl.nextshiki.SharedRes
import com.rcl.nextshiki.bottom_main
import com.rcl.nextshiki.components.newscomponent.mainpage.HomeSection
import com.rcl.nextshiki.components.newscomponent.mainpage.MainNewsComponent
import com.rcl.nextshiki.components.newscomponent.mainpage.subelements.CardElement
import com.rcl.nextshiki.compose.LocalAnimatedVisibilityScope
import com.rcl.nextshiki.compose.getLangRes
import com.rcl.nextshiki.compose.withLocalSharedTransition
import com.rcl.nextshiki.future_calendar
import com.rcl.nextshiki.home_calendar_soon
import com.rcl.nextshiki.home_calendar_close
import com.rcl.nextshiki.home_upcoming
import com.rcl.nextshiki.home_empty
import com.rcl.nextshiki.home_load_error
import com.rcl.nextshiki.home_loading
import com.rcl.nextshiki.home_lead_story
import com.rcl.nextshiki.main_calendar
import com.rcl.nextshiki.main_news
import com.rcl.nextshiki.models.topics.HotTopics
import com.rcl.nextshiki.past_calendar
import com.rcl.nextshiki.search_retry
import com.rcl.nextshiki.utils.extractLink
import com.rcl.nextshiki.compose.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNewsScreen(component: MainNewsComponent) {
    val vm = component.vm
    val calendar = vm.calendar.collectAsState()
    val news by vm.topics.collectAsState()
    var showSchedule by rememberSaveable { mutableStateOf(false) }
    val feedState = rememberLazyGridState()

    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val columns = when {
            maxWidth >= 1720.dp -> 3
            maxWidth >= 1120.dp -> 2
            else -> 1
        }
        val wide = maxWidth >= 700.dp
        val roomy = columns == 3
        val entries = (news as? HomeSection.Ready)?.items.orEmpty()
        val showLead = news is HomeSection.Loading || entries.isNotEmpty()
        val gutter = if (roomy) 32.dp else if (wide) 24.dp else 16.dp
        val columnGap = if (roomy) 24.dp else 16.dp
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Column(Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection)) {
            TopAppBar(
                title = {
                    Text(
                        stringResource(SharedRes.strings.bottom_main),
                        Modifier.padding(start = gutter - 16.dp).semantics { heading() },
                        style = if (roomy) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                    )
                },
                windowInsets = WindowInsets(0),
                scrollBehavior = scrollBehavior,
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = feedState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = gutter, end = gutter, top = 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(columnGap),
                verticalArrangement = Arrangement.spacedBy(if (roomy) 16.dp else if (columns > 1) 12.dp else 0.dp),
            ) {
                item("home-overview", span = { GridItemSpan(maxLineSpan) }) {
                    if (columns > 1 && showLead) {
                        val overviewHeight = if (roomy) 288.dp else 180.dp
                        Row(horizontalArrangement = Arrangement.spacedBy(columnGap)) {
                            Column(Modifier.weight(if (roomy) 2f else 1.3f)) {
                                LeadStory(entries.firstOrNull(), wide = true, component::navigateToNews, overviewHeight, roomy)
                            }
                            Column(Modifier.weight(1f)) {
                                CalendarSnapshot(
                                    calendar.value,
                                    wide = false,
                                    openSchedule = { showSchedule = true },
                                    component = component,
                                    count = if (roomy) 3 else 2,
                                    minHeight = overviewHeight,
                                    roomy = roomy,
                                )
                            }
                        }
                    } else {
                        CalendarSnapshot(calendar.value, wide, { showSchedule = true }, component)
                    }
                }
                newsFeed(news, entries, columns, wide, vm::retryTopics, component::navigateToNews)
            }
        }
    }

    if (showSchedule) {
        ScheduleDialog(calendar.value, { showSchedule = false }, component)
    }
}

private fun LazyGridScope.newsFeed(
    state: HomeSection<HotTopics>,
    entries: List<HotTopics>,
    columns: Int,
    wide: Boolean,
    retry: () -> Unit,
    navigate: (HotTopics) -> Unit,
) {
    item("news-title", span = { GridItemSpan(maxLineSpan) }) {
        Heading(
            stringResource(SharedRes.strings.main_news),
            Modifier.padding(top = if (columns == 1) 20.dp else 8.dp, bottom = if (columns == 1) 12.dp else 0.dp),
            loading = state is HomeSection.Loading,
            roomy = columns == 3,
        )
    }
    if (state is HomeSection.Loading || entries.isNotEmpty()) {
        if (columns == 1) item("news-lead") { LeadStory(entries.firstOrNull(), wide, navigate) }
        if (state is HomeSection.Loading) {
            items(maxOf(2, columns), key = { "news-row-placeholder:$it" }) {
                RowPlaceholder(Modifier.heightIn(min = if (columns == 3) 116.dp else 80.dp).padding(horizontal = 12.dp))
            }
        } else {
            items(entries.size - 1, key = { index -> "news:${entries[index + 1].id ?: "index:$index"}" }) { index ->
                val topic = entries[index + 1]
                Column(Modifier.padding(top = if (columns == 1 && index == 0) 12.dp else 0.dp)) {
                    NewsStory(topic, lead = false, wide = wide, tiled = columns > 1, roomy = columns == 3) {
                        navigate(topic)
                    }
                    if (columns == 1 && index + 1 < entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    } else {
        item("news-status", span = { GridItemSpan(maxLineSpan) }) { SectionStatus(state, retry) }
    }
}

@Composable
private fun LeadStory(
    topic: HotTopics?,
    wide: Boolean,
    navigate: (HotTopics) -> Unit,
    overviewHeight: Dp? = null,
    roomy: Boolean = false,
) {
    Crossfade(topic, label = "Lead story") { story ->
        if (story == null) LeadPlaceholder(wide, overviewHeight, roomy)
        else NewsStory(story, lead = true, wide = wide, overviewHeight = overviewHeight, roomy = roomy) { navigate(story) }
    }
}

@Composable
private fun CalendarSnapshot(
    state: HomeSection<CardElement>,
    wide: Boolean,
    openSchedule: () -> Unit,
    component: MainNewsComponent,
    count: Int = if (wide) 3 else 2,
    minHeight: Dp = 0.dp,
    roomy: Boolean = false,
) {
    val ready = state as? HomeSection.Ready
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.heightIn(min = minHeight).padding(bottom = 8.dp)) {
            Row(
                modifier = Modifier.padding(start = if (roomy) 20.dp else 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Heading(
                    stringResource(SharedRes.strings.home_upcoming),
                    Modifier.weight(1f).padding(vertical = 12.dp),
                    loading = state is HomeSection.Loading,
                    roomy = roomy,
                )
                if (!ready?.items.isNullOrEmpty()) {
                    FilledTonalButton(onClick = openSchedule) {
                        Text(stringResource(SharedRes.strings.main_calendar))
                    }
                }
            }
            Crossfade(state, label = "Upcoming releases") { current ->
                when (current) {
                    HomeSection.Loading -> SnapshotLayout(wide, count) {
                        RowPlaceholder(Modifier.heightIn(min = if (roomy) 72.dp else 60.dp).padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                    is HomeSection.Ready -> {
                        val upcoming = remember(current.items) {
                            current.items.sortedBy { it.nextEpisodeAt }
                                .map { it to component.vm.getCurrentTime(it.nextEpisodeAt) }
                                .filter { (_, hours) -> hours >= 0 }
                        }
                        if (upcoming.isEmpty()) {
                            Text(
                                stringResource(SharedRes.strings.home_empty),
                                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            val code by component.vm.languageRepo.localeVar.collectAsState()
                            SnapshotLayout(wide, minOf(count, upcoming.size)) { index ->
                                val (card, hours) = upcoming[index]
                                CalendarEntry(card, hours, code, roomy) { component.navigateToCard(card.id) }
                            }
                        }
                    }
                    HomeSection.Failed -> Column(Modifier.padding(horizontal = 16.dp)) {
                        SectionStatus(current, component.vm::retryCalendar)
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapshotLayout(wide: Boolean, count: Int, entry: @Composable (Int) -> Unit) {
    if (wide) {
        Row { repeat(count) { index -> Column(Modifier.weight(1f)) { entry(index) } } }
    } else {
        Column { repeat(count) { entry(it) } }
    }
}

@Composable
private fun ScheduleDialog(state: HomeSection<CardElement>, onDismiss: () -> Unit, component: MainNewsComponent) {
    Dialog(onDismissRequest = onDismiss) {
        val code by component.vm.languageRepo.localeVar.collectAsState()
        val cards = (state as? HomeSection.Ready)?.items.orEmpty()
        val sections = remember(cards) {
            cards.sortedBy { it.nextEpisodeAt }
                .map { it to component.vm.getCurrentTime(it.nextEpisodeAt) }
                .sortedBy { (_, hours) -> hours < 0 }
                .groupBy { (card, hours) -> card.nextEpisodeAt.substringBefore('T') to (hours < 0) }
        }
        Surface(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column {
                Heading(stringResource(SharedRes.strings.main_calendar), Modifier.padding(16.dp))
                LazyColumn(Modifier.heightIn(max = 480.dp).weight(1f, fill = false)) {
                    sections.forEach { (section, entries) ->
                        item("date:${section.first}:${section.second}") {
                            Text(
                                section.first,
                                Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        items(entries, key = { (card, _) -> card.id }) { (card, hours) ->
                            CalendarEntry(card, hours, code) {
                                onDismiss()
                                component.navigateToCard(card.id)
                            }
                        }
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).padding(8.dp)) {
                    Text(stringResource(SharedRes.strings.home_calendar_close))
                }
            }
        }
    }
}

@Composable
private fun CalendarEntry(card: CardElement, hours: Int, code: String, roomy: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        color = androidx.compose.ui.graphics.Color.Transparent,
        contentColor = colors.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.heightIn(min = if (roomy) 72.dp else 60.dp)
                .padding(horizontal = if (roomy) 20.dp else 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val poster = if (roomy) Modifier.size(width = 42.dp, height = 56.dp) else Modifier.size(width = 34.dp, height = 46.dp)
            Cover(card.imageLink, poster.clip(MaterialTheme.shapes.small))
            Column {
                Text(
                    text = getLangRes(code, russian = card.russian, english = card.name),
                    style = if (roomy) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        hours < 0 -> stringResource(SharedRes.strings.past_calendar)
                        hours == 0 -> stringResource(SharedRes.strings.home_calendar_soon)
                        else -> stringResource(SharedRes.strings.future_calendar, hours)
                    },
                    style = if (roomy) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                    color = if (hours < 0) colors.onSurfaceVariant else colors.primary,
                )
            }
        }
    }
}

@Composable
private fun Heading(
    text: String,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    roomy: Boolean = false,
) {
    val busy = if (loading) stringResource(SharedRes.strings.home_loading) else null
    Text(
        text = text,
        style = if (roomy) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
        modifier = modifier.semantics {
            heading()
            if (busy != null) stateDescription = busy
        },
    )
}

@Composable
private fun SectionStatus(state: HomeSection<*>, retry: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (state is HomeSection.Failed) {
            Text(stringResource(SharedRes.strings.home_load_error), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = retry) { Text(stringResource(SharedRes.strings.search_retry)) }
        } else {
            Text(stringResource(SharedRes.strings.home_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun NewsStory(
    topic: HotTopics,
    lead: Boolean,
    wide: Boolean,
    tiled: Boolean = false,
    overviewHeight: Dp? = null,
    roomy: Boolean = false,
    onClick: () -> Unit,
) {
    val image = remember(topic.htmlFooter) { extractLink(topic.htmlFooter, BuildConfig.DOMAIN) }
    val colors = MaterialTheme.colorScheme
    val shape = when {
        overviewHeight != null -> MaterialTheme.shapes.large
        lead -> MaterialTheme.shapes.extraLarge
        else -> MaterialTheme.shapes.medium
    }
    withLocalSharedTransition {
        val picture: @Composable (Modifier, Shape) -> Unit = { modifier, clipShape ->
            Cover(
                image,
                modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState("${topic.id} news image"),
                    animatedVisibilityScope = LocalAnimatedVisibilityScope.current,
                    clipInOverlayDuringTransition = OverlayClip(clipShape),
                ),
            )
        }
        val details: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (overviewHeight != null) LeadLabel(roomy = roomy)
                topic.topicTitle?.let { title ->
                    Text(
                        text = title,
                        style = when {
                            lead && roomy -> MaterialTheme.typography.headlineMedium
                            lead && wide -> MaterialTheme.typography.headlineSmall
                            lead || roomy -> MaterialTheme.typography.titleLarge
                            else -> MaterialTheme.typography.titleMedium
                        },
                        maxLines = if (lead) 4 else 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.sharedBounds(
                            rememberSharedContentState("${topic.id} news title"),
                            LocalAnimatedVisibilityScope.current,
                        ),
                    )
                }
                topic.user?.nickname?.let { author ->
                    Text(
                        text = author,
                        style = if (roomy) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.sharedBounds(
                            rememberSharedContentState("${topic.id} news source nickname"),
                            LocalAnimatedVisibilityScope.current,
                        ),
                    )
                }
            }
        }
        if (lead) {
            Card(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = overviewHeight ?: 0.dp)
                        .padding(if (overviewHeight == null) 12.dp else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (overviewHeight == null) 12.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val textPadding = if (overviewHeight == null) 4.dp else if (roomy) 24.dp else 16.dp
                    details(Modifier.weight(1f).padding(textPadding))
                    if (image != null) {
                        if (overviewHeight != null) {
                            picture(Modifier.weight(0.7f).height(overviewHeight), shape)
                        } else {
                            picture(leadMedia(wide).clip(MaterialTheme.shapes.medium), MaterialTheme.shapes.medium)
                        }
                    }
                }
            }
        } else {
            Surface(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                color = if (tiled) colors.surfaceContainerLow else colors.surface,
                shape = shape,
            ) {
                Row(
                    modifier = Modifier.heightIn(min = if (roomy) 116.dp else if (tiled) 92.dp else 80.dp)
                        .padding(horizontal = if (roomy) 16.dp else 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    details(Modifier.weight(1f))
                    if (image != null) {
                        val thumbnail = if (roomy) Modifier.size(width = 116.dp, height = 76.dp) else Modifier.size(width = 88.dp, height = 58.dp)
                        picture(thumbnail.clip(shape), shape)
                    }
                }
            }
        }
    }
}

private fun leadMedia(wide: Boolean): Modifier = if (wide) {
    Modifier.size(width = 280.dp, height = 152.dp)
} else {
    Modifier.size(width = 96.dp, height = 96.dp)
}

@Composable
private fun LeadPlaceholder(wide: Boolean, overviewHeight: Dp?, roomy: Boolean) {
    Surface(
        shape = if (overviewHeight != null) MaterialTheme.shapes.large else MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = overviewHeight ?: 0.dp)
                .padding(if (overviewHeight == null) 12.dp else 0.dp),
            horizontalArrangement = Arrangement.spacedBy(if (overviewHeight == null) 12.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val textPadding = if (overviewHeight == null) 4.dp else if (roomy) 24.dp else 16.dp
            Column(Modifier.weight(1f).padding(textPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (overviewHeight != null) LeadLabel(loading = true, roomy = roomy)
                Placeholder(Modifier.fillMaxWidth(0.85f).height(20.dp))
                Placeholder(Modifier.fillMaxWidth(0.65f).height(20.dp))
                Placeholder(Modifier.fillMaxWidth(0.25f).height(12.dp))
            }
            if (overviewHeight != null) {
                Spacer(Modifier.weight(0.7f).height(overviewHeight).background(MaterialTheme.colorScheme.surfaceContainerHighest))
            } else {
                Placeholder(leadMedia(wide))
            }
        }
    }
}

@Composable
private fun LeadLabel(loading: Boolean = false, roomy: Boolean = false) {
    val busy = if (loading) stringResource(SharedRes.strings.home_loading) else null
    Text(
        stringResource(SharedRes.strings.home_lead_story),
        Modifier.padding(bottom = 4.dp).semantics {
            heading()
            if (busy != null) stateDescription = busy
        },
        style = if (roomy) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun RowPlaceholder(modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Placeholder(Modifier.size(width = 42.dp, height = 44.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Placeholder(Modifier.fillMaxWidth(0.82f).height(14.dp))
            Placeholder(Modifier.fillMaxWidth(0.45f).height(10.dp))
        }
    }
}

@Composable
private fun Placeholder(modifier: Modifier) {
    Spacer(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.small))
}

@Composable
private fun Cover(url: String?, modifier: Modifier) {
    val context = LocalPlatformContext.current
    val request = remember(context, url) { ImageRequest.Builder(context).data(url).crossfade(160).build() }
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
}
