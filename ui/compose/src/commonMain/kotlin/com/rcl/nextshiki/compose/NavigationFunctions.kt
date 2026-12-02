package com.rcl.nextshiki.compose

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.rcl.nextshiki.SharedRes
import com.rcl.nextshiki.bottom_main
import com.rcl.nextshiki.bottom_profile
import com.rcl.nextshiki.bottom_search
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.components.RootComponent.TopLevelChild
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.SearchScreenConfiguration.SearchedElementConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelType
import com.rcl.nextshiki.components.isSectionRoot
import com.rcl.nextshiki.compose.screens.MainNewsScreen
import com.rcl.nextshiki.compose.screens.MainProfileScreen
import com.rcl.nextshiki.compose.screens.MainSearchScreen
import com.rcl.nextshiki.compose.screens.NewsPageScreen
import com.rcl.nextshiki.compose.screens.ProfileHistoryScreen
import com.rcl.nextshiki.compose.screens.SearchedElementScreen
import com.rcl.nextshiki.compose.screens.SettingsScreen
import dev.icerock.moko.resources.StringResource
import com.rcl.nextshiki.compose.resources.Res
import com.rcl.nextshiki.compose.resources.ic_account_circle
import com.rcl.nextshiki.compose.resources.ic_account_circle_filled
import com.rcl.nextshiki.compose.resources.ic_home
import com.rcl.nextshiki.compose.resources.ic_home_filled
import com.rcl.nextshiki.compose.resources.ic_search
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

val screens = listOf(
    Routes(
        name = SharedRes.strings.bottom_main,
        configuration = RootComponent.TopLevelConfiguration.MainScreenConfiguration.MainNewsConfiguration,
        outlinedIcon = Res.drawable.ic_home,
        filledIcon = Res.drawable.ic_home_filled
    ),
    Routes(
        name = SharedRes.strings.bottom_search,
        configuration = RootComponent.TopLevelConfiguration.SearchScreenConfiguration.MainSearchConfiguration,
        outlinedIcon = Res.drawable.ic_search,
        filledIcon = Res.drawable.ic_search
    ),
    Routes(
        name = SharedRes.strings.bottom_profile,
        configuration = RootComponent.TopLevelConfiguration.ProfileScreenConfiguration.MainProfileConfiguration,
        outlinedIcon = Res.drawable.ic_account_circle,
        filledIcon = Res.drawable.ic_account_circle_filled
    )
)

@Composable
fun AdaptiveNavigation(
    rootComponent: RootComponent,
    compact: Boolean,
    drawer: Boolean,
    windowWidth: Dp,
    verticalFold: IntRect?,
) {
    val stack by rootComponent.childStack.subscribeAsState()
    val activeSection = (stack.backStack + stack.active).lastOrNull { it.configuration.isSectionRoot }
        ?.configuration?.topLevelType ?: stack.active.configuration.topLevelType
    Scaffold(
        content = { paddings ->
            Row(Modifier.fillMaxSize().padding(paddings)) {
                if (!compact) SideNavigation(rootComponent, activeSection, drawer)
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    ScreenContent(stack, windowWidth, verticalFold)
                }
            }
        },
        bottomBar = {
            if (compact) NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                screens.forEach { item ->
                    val selected =
                        activeSection == item.configuration.topLevelType
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            rootComponent.navigateTo(item.configuration)
                        },
                        label = {
                            Text(
                                text = stringResource(item.name),
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = vectorResource(if (selected) item.filledIcon else item.outlinedIcon),
                                contentDescription = null,
                            )
                        }
                    )
                }
            }
        }
    )
}

@Composable
private fun SideNavigation(rootComponent: RootComponent, activeSection: TopLevelType, expanded: Boolean) {
    if (!expanded) {
        NavigationRail(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            header = { Spacer(Modifier.padding(top = 12.dp)) },
        ) {
            screens.forEach { item ->
                val selected =
                    activeSection == item.configuration.topLevelType
                NavigationRailItem(
                    selected = selected,
                    onClick = {
                        rootComponent.navigateTo(item.configuration)
                    },
                    label = {
                        Text(
                            text = stringResource(item.name),
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = vectorResource(if (selected) item.filledIcon else item.outlinedIcon),
                            contentDescription = null,
                        )
                    }
                )
            }
        }
    } else {
        Surface(
            modifier = Modifier.width(176.dp).fillMaxHeight(),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Nextshiki",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 12.dp),
                )
                screens.forEach { item ->
                    val selected =
                        activeSection == item.configuration.topLevelType
                    NavigationDrawerItem(
                        selected = selected,
                        onClick = {
                            rootComponent.navigateTo(item.configuration)
                        },
                        label = {
                            Text(
                                text = stringResource(item.name),
                                fontWeight = FontWeight.SemiBold,
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = vectorResource(if (selected) item.filledIcon else item.outlinedIcon),
                                contentDescription = null,
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenContent(
    stack: ChildStack<TopLevelConfiguration, TopLevelChild>,
    windowWidth: Dp,
    verticalFold: IntRect?,
) {
    val state = rememberSaveableStateHolder()
    val knownKeys = remember { mutableSetOf<String>() }
    val entries = stack.backStack + stack.active
    SideEffect {
        val activeKeys = entries.mapTo(mutableSetOf()) { it.key }
        (knownKeys - activeKeys).forEach(state::removeState)
        knownKeys.clear()
        knownKeys.addAll(activeKeys)
    }
    val sectionIndex = entries.indexOfLast { it.configuration.isSectionRoot }
    val section = entries.getOrNull(sectionIndex)
    val selection = entries.getOrNull(sectionIndex + 1)?.configuration as? SearchedElementConfiguration

    var contentLeftPx by remember { mutableStateOf<Float?>(null) }
    BoxWithConstraints(
        Modifier.fillMaxSize().onGloballyPositioned { contentLeftPx = it.positionInWindow().x },
    ) {
        val contentWidth = maxWidth
        val density = LocalDensity.current
        val foldLeftPx = contentLeftPx?.let { left -> verticalFold?.let { it.left - left } }
        val hasFold = foldLeftPx != null && verticalFold != null
        val foldGap = if (hasFold) with(density) { verticalFold.width.toDp() } else 0.dp
        val primaryWidth = if (foldLeftPx != null) {
            with(density) { foldLeftPx.toDp() }
        } else {
            contentWidth - windowWidth / 2
        }
        val detailWidth = contentWidth - primaryWidth - foldGap
        val twoPane = section != null && (hasFold || windowWidth >= 840.dp) &&
            primaryWidth >= 200.dp && detailWidth >= 240.dp
        val animateSplit = twoPane && !hasFold
        val primary = section ?: stack.active
        val detail = stack.active.takeUnless { it == primary }
        val panel = detail?.let { it to (twoPane && entries.size == sectionIndex + 2) }
        val visibility = remember { MutableTransitionState(panel != null) }
        SideEffect { visibility.targetState = panel != null }
        val animateSearchPlacement = animateSplit && primary.instance is TopLevelChild.SearchScreenChild.MainSearchScreenChild
        // Search tiles move to their new slots while the panel is sliding.
        val split = twoPane && panel != null &&
            (animateSearchPlacement || !animateSplit || visibility.currentState && visibility.isIdle)
        val listWidth = if (split) primaryWidth else contentWidth

        Box(Modifier.fillMaxSize().clipToBounds()) {
            if (twoPane || detail == null || !visibility.currentState) {
                ScreenPane(
                    child = primary,
                    state = state,
                    selection = selection,
                    searchReferenceWidth = contentWidth,
                    animateSearchPlacement = animateSearchPlacement,
                    modifier = Modifier.align(AbsoluteAlignment.CenterLeft).width(listWidth).fillMaxHeight(),
                )
            }
            AnimatedVisibility(
                visibleState = visibility,
                modifier = Modifier.align(AbsoluteAlignment.CenterRight)
                    .width(if (twoPane) detailWidth else contentWidth).fillMaxHeight(),
                enter = if (animateSplit) {
                    slideInHorizontally(tween(220, easing = LinearOutSlowInEasing)) { it }
                } else EnterTransition.None,
                exit = if (animateSplit) slideOutHorizontally(tween(180)) { it } else ExitTransition.None,
            ) {
                var lastPanel by remember { mutableStateOf(panel) }
                SideEffect { if (panel != null) lastPanel = panel }
                val (entry, closePane) = panel ?: lastPanel ?: return@AnimatedVisibility
                Surface(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxSize()) {
                        if (twoPane) VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ScreenPane(
                            child = entry,
                            state = state,
                            closePane = closePane,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ScreenPane(
    child: Child.Created<TopLevelConfiguration, TopLevelChild>,
    state: SaveableStateHolder,
    modifier: Modifier,
    selection: SearchedElementConfiguration? = null,
    searchReferenceWidth: Dp? = null,
    animateSearchPlacement: Boolean = false,
    closePane: Boolean = false,
) {
    Box(modifier) {
        SharedTransitionScopeProvider {
            AnimatedContent(
                targetState = child,
                contentKey = { it.key },
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.fillMaxSize(),
                label = "Nextshiki pane",
            ) { entry ->
                state.SaveableStateProvider(entry.key) {
                    ProvideAnimatedVisibilityScope {
                        when (val instance = entry.instance) {
                            is TopLevelChild.MainScreenChild.MainNewsChild -> MainNewsScreen(instance.component)
                            is TopLevelChild.MainScreenChild.NewsPageChild -> NewsPageScreen(instance.component, closePane)
                            is TopLevelChild.SearchScreenChild.MainSearchScreenChild ->
                                MainSearchScreen(
                                    component = instance.component,
                                    selection = selection?.let { it.contentType to it.cardModel.id },
                                    referenceWidth = searchReferenceWidth,
                                    animatePlacement = animateSearchPlacement,
                                )
                            is TopLevelChild.SearchScreenChild.SearchedElementChild ->
                                SearchedElementScreen(instance.component, closePane)
                            is TopLevelChild.ProfileScreenChild.MainProfileScreenChild -> MainProfileScreen(instance.component)
                            is TopLevelChild.ProfileScreenChild.ProfileHistoryScreenChild -> ProfileHistoryScreen(instance.component)
                            is TopLevelChild.ProfileScreenChild.SettingsScreenChild -> SettingsScreen(instance.component)
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

data class Routes(
    val name: StringResource,
    val configuration: RootComponent.TopLevelConfiguration,
    val outlinedIcon: DrawableResource,
    val filledIcon: DrawableResource,
)
