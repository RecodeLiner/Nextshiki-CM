package com.rcl.nextshiki.compose.screens

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import coil3.compose.AsyncImage
import com.rcl.nextshiki.SharedRes
import com.rcl.nextshiki.bottom_search
import com.rcl.nextshiki.components.searchcomponent.mainsearchscreen.GenreCatalog
import com.rcl.nextshiki.components.searchcomponent.mainsearchscreen.MainSearchComponent
import com.rcl.nextshiki.compose.labelResource
import com.rcl.nextshiki.compose.LocalAnimatedVisibilityScope
import com.rcl.nextshiki.compose.getLangRes
import com.rcl.nextshiki.compose.withLocalSharedTransition
import com.rcl.nextshiki.domain.search.GenreFilter
import com.rcl.nextshiki.domain.search.SearchGenre
import com.rcl.nextshiki.domain.search.SearchHit
import com.rcl.nextshiki.domain.search.SearchQuery
import com.rcl.nextshiki.domain.search.SearchType
import com.rcl.nextshiki.score_in_object
import com.rcl.nextshiki.search_apply
import com.rcl.nextshiki.search_cancel
import com.rcl.nextshiki.search_clear
import com.rcl.nextshiki.search_example
import com.rcl.nextshiki.search_filter
import com.rcl.nextshiki.search_genre_clear
import com.rcl.nextshiki.search_genre_exclude
import com.rcl.nextshiki.search_genre_excluded
import com.rcl.nextshiki.search_genre_include
import com.rcl.nextshiki.search_genre_included
import com.rcl.nextshiki.search_genres_selected
import com.rcl.nextshiki.search_genres_available
import com.rcl.nextshiki.search_genres_query
import com.rcl.nextshiki.search_load_error
import com.rcl.nextshiki.search_no_results
import com.rcl.nextshiki.search_retry
import com.rcl.nextshiki.text_empty
import com.rcl.nextshiki.compose.stringResource
import com.rcl.nextshiki.compose.resources.Res
import com.rcl.nextshiki.compose.resources.ic_check
import com.rcl.nextshiki.compose.resources.ic_close
import com.rcl.nextshiki.compose.resources.ic_image
import com.rcl.nextshiki.compose.resources.ic_search
import com.rcl.nextshiki.compose.resources.ic_star
import com.rcl.nextshiki.compose.resources.ic_tune
import org.jetbrains.compose.resources.vectorResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainSearchScreen(
    component: MainSearchComponent,
    selection: Pair<SearchType, Int>? = null,
    referenceWidth: Dp? = null,
    animatePlacement: Boolean = false,
) {
    val vm = component.vm
    val language by vm.languageRepo.localeVar.collectAsState()
    val currentType by vm.currentType.collectAsState()
    val criteria by vm.criteria.collectAsState()
    val filterSelections by vm.filters.collectAsState()
    val list = vm.pagingDataFlow.collectAsLazyPagingItems()
    var showFilters by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val availableWidth = maxWidth
        val fullWidth = referenceWidth ?: availableWidth
        val gutter = if (fullWidth >= 1720.dp) 32.dp else if (fullWidth >= 700.dp) 24.dp else 16.dp
        val roomyCards = fullWidth >= 1720.dp
        val gap = if (roomyCards) 20.dp else 12.dp
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Text(
                        stringResource(SharedRes.strings.bottom_search),
                        Modifier.padding(start = gutter - 16.dp).semantics { heading() },
                        style = if (availableWidth >= 1720.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                    )
                },
                windowInsets = WindowInsets(0),
            )
            Column(Modifier.fillMaxWidth().padding(horizontal = gutter)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchInput(vm, Modifier.weight(1f))
                    if (currentType.supportsGenreFilters) {
                        val count = filterSelections[currentType]?.size ?: 0
                        FilledTonalButton(
                            onClick = {
                                vm.loadGenres()
                                showFilters = true
                            },
                            modifier = Modifier.fillMaxHeight(),
                            shape = MaterialTheme.shapes.extraLarge,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Icon(vectorResource(Res.drawable.ic_tune), null, Modifier.size(18.dp))
                            Text(
                                stringResource(SharedRes.strings.search_filter) + if (count > 0) " ($count)" else "",
                                Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
                FlowRow(
                    Modifier.padding(top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchType.entries.forEach { type ->
                        FilterChip(
                            selected = currentType == type,
                            onClick = { vm.updateType(type) },
                            label = { Text(stringResource(type.labelResource)) },
                            leadingIcon = if (currentType == type) {
                                { Icon(vectorResource(Res.drawable.ic_check), null, Modifier.size(16.dp)) }
                            } else null,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            key(criteria) {
                SearchResults(
                    criteria, list, language, availableWidth, fullWidth, gutter, gap, roomyCards,
                    selection = selection,
                    onOpen = component::navigateToSearchedObject,
                    animatePlacement = animatePlacement,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showFilters && currentType.supportsGenreFilters) {
        val genres by vm.genres.collectAsState()
        GenreDialog(
            genres = genres,
            type = currentType,
            selection = filterSelections[currentType].orEmpty(),
            language = language,
            retry = vm::loadGenres,
            dismiss = { showFilters = false },
            apply = {
                vm.applyFilters(currentType, it)
                showFilters = false
            },
        )
    }
}

@Composable
private fun SearchInput(vm: MainSearchComponent.MainSearchViewModel, modifier: Modifier) {
    val text by vm.text.collectAsState()
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = text,
        onValueChange = vm::onSearchBarValueChange,
        modifier = modifier,
        placeholder = { Text(stringResource(SharedRes.strings.search_example)) },
        singleLine = true,
        leadingIcon = { Icon(vectorResource(Res.drawable.ic_search), null) },
        trailingIcon = if (text.isNotEmpty()) {
            {
                IconButton(onClick = { vm.onSearchBarValueChange("") }) {
                    Icon(vectorResource(Res.drawable.ic_close), stringResource(SharedRes.strings.search_clear))
                }
            }
        } else null,
        shape = MaterialTheme.shapes.extraLarge,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
    )
}

@Composable
private fun SearchResults(
    criteria: SearchQuery,
    results: LazyPagingItems<SearchHit>,
    language: String,
    availableWidth: Dp,
    referenceWidth: Dp,
    gutter: Dp,
    gap: Dp,
    roomy: Boolean,
    selection: Pair<SearchType, Int>?,
    onOpen: (SearchHit) -> Unit,
    animatePlacement: Boolean,
    modifier: Modifier = Modifier,
) {
    val refresh = results.loadState.refresh
    val append = results.loadState.append
    val snapshot = results.itemSnapshotList
    val count = snapshot.size
    val showShimmer = !criteria.needsQuery && if (count == 0) {
        refresh is LoadState.Loading
    } else {
        refresh !is LoadState.Error && append is LoadState.Loading
    }
    val shimmer = if (showShimmer) {
        rememberInfiniteTransition(label = "Search skeletons").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 1400, easing = LinearEasing)),
            label = "Shimmer position",
        )
    } else null
    val ratio = if (criteria.type.supportsGenreFilters) 0.75f else 1f
    val minTile = if (roomy) 212.dp else 144.dp
    val density = LocalDensity.current
    val columns = remember(referenceWidth, gutter, gap, minTile, density) {
        with(density) {
            val referenceContent = (referenceWidth.roundToPx() - 2 * gutter.roundToPx()).coerceAtLeast(0)
            val tileWidth = with(GridCells.Adaptive(minTile)) {
                calculateCrossAxisCellSizes(referenceContent, gap.roundToPx()).first().toDp()
            }
            GridCells.FixedSize(tileWidth.coerceAtLeast(1.dp))
        }
    }
    val placeholderCount = with(density) {
        val contentWidth = (availableWidth.roundToPx() - 2 * gutter.roundToPx()).coerceAtLeast(0)
        2 * with(columns) { calculateCrossAxisCellSizes(contentWidth, gap.roundToPx()).size }
    }
    val gridState = rememberLazyGridState()
    LaunchedEffect(results, gridState, criteria.needsQuery) {
        if (criteria.needsQuery) return@LaunchedEffect
        snapshotFlow {
            val loadState = results.loadState
            val lastIndex = results.itemCount - 1
            val appendState = loadState.append
            if (lastIndex >= 0 &&
                loadState.refresh is LoadState.NotLoading &&
                appendState is LoadState.NotLoading && !appendState.endOfPaginationReached &&
                gridState.layoutInfo.visibleItemsInfo.any { it.index == lastIndex && it.contentType == "result" }
            ) lastIndex else null
        }.collect { index ->
            if (index != null && index < results.itemCount) {
                results[index]
            }
        }
    }
    Box(modifier.fillMaxWidth()) {
        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier.fillMaxSize(),
            state = gridState,
            contentPadding = PaddingValues(horizontal = gutter, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            if (criteria.needsQuery) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SearchMessage(stringResource(SharedRes.strings.search_example))
                }
            } else if (count == 0) {
                when (refresh) {
                    LoadState.Loading -> items(placeholderCount, contentType = { "placeholder" }) { index ->
                        ResultPlaceholder(ratio, roomy, shimmer, announceLoading = index == 0)
                    }
                    is LoadState.Error -> item(span = { GridItemSpan(maxLineSpan) }) {
                        SearchMessage(stringResource(SharedRes.strings.search_load_error), results::retry)
                    }
                    else -> item(span = { GridItemSpan(maxLineSpan) }) {
                        SearchMessage(stringResource(SharedRes.strings.search_no_results))
                    }
                }
            } else {
                if (refresh is LoadState.Loading) {
                    item("refresh", span = { GridItemSpan(maxLineSpan) }) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                }
                items(count, key = { index ->
                    val item = snapshot[index]
                    "${item?.type}:${item?.id}:$index"
                }, contentType = { "result" }) { index ->
                    val item = snapshot[index]
                    if (item != null) {
                        val isSelected = selection?.first == item.type && selection.second == item.id
                        val placement = if (animatePlacement) {
                            Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = tween(240))
                        } else Modifier
                        ResultCard(item, language, roomy, isSelected, placement) { onOpen(item) }
                    }
                }
                if (refresh is LoadState.Error || append is LoadState.Error) {
                    item("error", span = { GridItemSpan(maxLineSpan) }) {
                        SearchMessage(stringResource(SharedRes.strings.search_load_error), results::retry)
                    }
                } else if (append is LoadState.Loading) {
                    items(placeholderCount, key = { "append-$it" }, contentType = { "placeholder" }) { index ->
                        ResultPlaceholder(ratio, roomy, shimmer, announceLoading = index == 0)
                    }
                }
            }
        }
        if (count > 0 && !criteria.needsQuery) {
            SearchScrollbar(
                state = gridState,
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = 4.dp),
            )
        }
    }
}

@Composable
internal expect fun SearchScrollbar(state: LazyGridState, modifier: Modifier)

@Composable
private fun SearchMessage(message: String, retry: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (retry != null) TextButton(onClick = retry) { Text(stringResource(SharedRes.strings.search_retry)) }
    }
}

@Composable
private fun ResultPlaceholder(ratio: Float, roomy: Boolean, shimmer: State<Float>?, announceLoading: Boolean) {
    val titleStyle = if (roomy) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall
    val titleHeight = with(LocalDensity.current) { titleStyle.lineHeight.toDp() } * 2 + 24.dp
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.clearAndSetSemantics {
            if (announceLoading) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        },
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerLow,
    ) {
        Column {
            Spacer(
                Modifier.fillMaxWidth().aspectRatio(ratio)
                    .background(colors.surfaceContainerHighest)
                    .drawWithCache {
                        val bandWidth = size.width * 0.8f
                        val bandSize = Size(bandWidth, size.height)
                        val brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, colors.surfaceBright, Color.Transparent),
                            endX = bandWidth,
                        )
                        onDrawBehind {
                            if (shimmer != null) {
                                val offset = (size.width + bandWidth) * shimmer.value - bandWidth
                                clipRect {
                                    translate(left = offset) { drawRect(brush, size = bandSize) }
                                }
                            }
                        }
                    },
            )
            Spacer(Modifier.height(titleHeight))
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ResultCard(
    item: SearchHit,
    language: String,
    roomy: Boolean,
    isSelected: Boolean,
    modifier: Modifier,
    onOpen: () -> Unit,
) {
    val url = item.posterUrl
    val english = item.name.orEmpty().ifBlank { item.russianName.orEmpty() }
    val name = getLangRes(language, english = english, russian = item.russianName.orEmpty().ifBlank { english })
    val colors = MaterialTheme.colorScheme
    val ratio = if (item.type.supportsGenreFilters) 0.75f else 1f
    Card(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth().semantics { selected = isSelected },
        shape = MaterialTheme.shapes.medium,
        border = if (isSelected) BorderStroke(2.dp, colors.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) colors.secondaryContainer else colors.surfaceContainerLow,
            contentColor = if (isSelected) colors.onSecondaryContainer else colors.onSurface,
        ),
    ) {
        withLocalSharedTransition {
            Box(
                Modifier.fillMaxWidth().aspectRatio(ratio).sharedBounds(
                    rememberSharedContentState("searched_card_${item.id}_image"),
                    LocalAnimatedVisibilityScope.current,
                ).background(colors.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(vectorResource(Res.drawable.ic_image), null, tint = colors.onSurfaceVariant)
                if (url != null) {
                    AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
                val score = item.score?.takeIf { it.toDoubleOrNull()?.let { value -> value > 0 && value <= 10 } == true }
                if (score != null && item.type.supportsGenreFilters) {
                    val scoreLabel = stringResource(SharedRes.strings.score_in_object)
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                            .clearAndSetSemantics { contentDescription = "$scoreLabel $score" },
                        shape = MaterialTheme.shapes.small,
                        color = colors.inverseSurface,
                        contentColor = colors.inverseOnSurface,
                    ) {
                        Row(
                            Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(vectorResource(Res.drawable.ic_star), null, Modifier.size(14.dp))
                            Text(score, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            Text(
                name.ifBlank { stringResource(SharedRes.strings.text_empty) },
                modifier = Modifier.padding(12.dp).sharedBounds(
                    rememberSharedContentState("searched_card_${item.id}_name"),
                    LocalAnimatedVisibilityScope.current,
                ),
                style = if (roomy) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GenreDialog(
    genres: GenreCatalog,
    type: SearchType,
    selection: Map<Int, GenreFilter>,
    language: String,
    retry: () -> Unit,
    dismiss: () -> Unit,
    apply: (Map<Int, GenreFilter>) -> Unit,
) {
    var draft by remember(type, selection) { mutableStateOf(selection) }
    var query by rememberSaveable(type) { mutableStateOf("") }
    var mode by rememberSaveable(type) { mutableStateOf(GenreFilter.Include) }
    val listState = rememberLazyListState()
    val term = query.trim()
    LaunchedEffect(term) { listState.scrollToItem(0) }
    Dialog(onDismissRequest = dismiss) {
        val focus = LocalFocusManager.current
        Surface(
            Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    stringResource(SharedRes.strings.search_filter),
                    Modifier.padding(bottom = 12.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(SharedRes.strings.search_genres_query)) },
                    leadingIcon = { Icon(vectorResource(Res.drawable.ic_search), contentDescription = null) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(vectorResource(Res.drawable.ic_close), stringResource(SharedRes.strings.search_clear))
                            }
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                )
                val includeLabel = stringResource(SharedRes.strings.search_genre_include)
                val excludeLabel = stringResource(SharedRes.strings.search_genre_exclude)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp)) {
                    SegmentedButton(
                        selected = mode == GenreFilter.Include,
                        onClick = { mode = GenreFilter.Include },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) { Text(includeLabel) }
                    SegmentedButton(
                        selected = mode == GenreFilter.Exclude,
                        onClick = { mode = GenreFilter.Exclude },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) { Text(excludeLabel) }
                }
                when (genres) {
                    GenreCatalog.Idle, GenreCatalog.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    GenreCatalog.Failed -> SearchMessage(stringResource(SharedRes.strings.search_load_error), retry)
                    is GenreCatalog.Ready -> {
                        val choices = remember(genres, type, term) {
                            genres.items.filter { genre ->
                                genre.appliesTo(type) && (term.isEmpty() ||
                                    genre.name?.contains(term, ignoreCase = true) == true ||
                                    genre.russianName?.contains(term, ignoreCase = true) == true)
                            }
                        }
                        val (chosen, available) = remember(choices, draft) {
                            choices.partition { it.id in draft }
                        }
                        if (choices.isEmpty()) {
                            SearchMessage(stringResource(SharedRes.strings.search_no_results))
                        } else {
                            val selectedHeading = stringResource(SharedRes.strings.search_genres_selected)
                            val availableHeading = stringResource(SharedRes.strings.search_genres_available)
                            val actionLabel = if (mode == GenreFilter.Include) includeLabel else excludeLabel
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.heightIn(max = 440.dp).weight(1f, fill = false),
                            ) {
                                if (chosen.isNotEmpty()) item("selected-genres") { GenreHeading(selectedHeading) }
                                val ordered = chosen + available
                                items(ordered.size, key = { ordered[it].id }) { index ->
                                    val genre = ordered[index]
                                    val name = genre.localizedName(language)
                                    val current = draft[genre.id]
                                    val removeLabel = stringResource(SharedRes.strings.search_genre_clear, name)
                                    if (chosen.isNotEmpty() && index == chosen.size) {
                                        HorizontalDivider(Modifier.padding(top = 4.dp))
                                        GenreHeading(availableHeading)
                                    } else if (index > 0) {
                                        HorizontalDivider(Modifier.padding(horizontal = 12.dp))
                                    }
                                    GenreChoice(
                                        name = name,
                                        state = current,
                                        actionLabel = if (current == mode) removeLabel else actionLabel,
                                        removeLabel = removeLabel,
                                        onSelect = {
                                            draft = if (current == mode) draft - genre.id else draft + (genre.id to mode)
                                        },
                                        onClear = { draft = draft - genre.id },
                                    )
                                }
                            }
                        }
                    }
                }
                FlowRow(
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    if (draft.isNotEmpty()) TextButton(onClick = { draft = emptyMap() }) {
                        Text(stringResource(SharedRes.strings.search_clear))
                    }
                    TextButton(onClick = dismiss) { Text(stringResource(SharedRes.strings.search_cancel)) }
                    FilledTonalButton(onClick = { apply(draft) }, enabled = draft != selection) {
                        Text(stringResource(SharedRes.strings.search_apply))
                    }
                }
            }
        }
    }
}

private fun SearchGenre.localizedName(language: String): String {
    val english = name ?: russianName.orEmpty()
    return getLangRes(language, russian = russianName ?: english, english = english)
}

@Composable
private fun GenreHeading(title: String) {
    Text(
        title,
        Modifier.padding(start = 12.dp, top = 12.dp, bottom = 4.dp).semantics { heading() },
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun GenreChoice(
    name: String,
    state: GenreFilter?,
    actionLabel: String,
    removeLabel: String,
    onSelect: () -> Unit,
    onClear: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f)
                .heightIn(min = 48.dp)
                .clickable(onClickLabel = actionLabel, role = Role.Button, onClick = onSelect)
                .padding(start = 12.dp, end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, Modifier.weight(1f).padding(vertical = 8.dp), style = MaterialTheme.typography.bodyLarge)
            if (state != null) {
                val included = state == GenreFilter.Include
                Text(
                    stringResource(if (included) SharedRes.strings.search_genre_included else SharedRes.strings.search_genre_excluded),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (included) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                )
            }
        }
        if (state != null) {
            IconButton(onClick = onClear) {
                Icon(vectorResource(Res.drawable.ic_close), removeLabel)
            }
        }
    }
}
