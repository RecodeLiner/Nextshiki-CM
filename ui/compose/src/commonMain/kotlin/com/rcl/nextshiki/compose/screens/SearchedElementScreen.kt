package com.rcl.nextshiki.compose.screens

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.rcl.nextshiki.SharedRes
import com.rcl.nextshiki.components.searchcomponent.searchedelementscreen.SearchedElementComponent
import com.rcl.nextshiki.compose.labelResource
import com.rcl.nextshiki.compose.screens.content.SearchedContentCommon
import com.rcl.nextshiki.home_calendar_close
import com.rcl.nextshiki.news_back
import com.rcl.nextshiki.compose.stringResource
import com.rcl.nextshiki.compose.resources.Res
import com.rcl.nextshiki.compose.resources.ic_arrow_back
import com.rcl.nextshiki.compose.resources.ic_close
import org.jetbrains.compose.resources.vectorResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchedElementScreen(component: SearchedElementComponent, closePane: Boolean = false) {
    val vm = component.vm
    val language by vm.languageRepo.localeVar.collectAsState()
    val data by vm.searchedElement.collectAsState()
    val loadState by vm.loadState.collectAsState()
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val gutter = if (maxWidth >= 1400.dp) 40.dp else if (maxWidth >= 360.dp) 24.dp else 20.dp
        Scaffold(
            modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
            contentWindowInsets = WindowInsets(0),
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(vm.contentType.labelResource)) },
                    navigationIcon = {
                        IconButton(
                            onClick = component::popBack,
                            modifier = Modifier.padding(start = gutter - 16.dp),
                        ) {
                            Icon(
                                if (closePane) vectorResource(Res.drawable.ic_close) else vectorResource(Res.drawable.ic_arrow_back),
                                stringResource(if (closePane) SharedRes.strings.home_calendar_close else SharedRes.strings.news_back),
                            )
                        }
                    },
                    windowInsets = WindowInsets(0),
                    scrollBehavior = scroll,
                )
            },
        ) { insets ->
            SearchedContentCommon(
                searchType = vm.contentType,
                language = language,
                data = data,
                loadState = loadState,
                onRetry = vm::retry,
                navigate = component::navigateTo,
                modifier = Modifier.padding(insets),
            )
        }
    }
}
