package com.rcl.nextshiki.compose.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import com.rcl.nextshiki.SharedRes
import com.rcl.nextshiki.copy_id
import com.rcl.nextshiki.copy_link
import com.rcl.nextshiki.logout
import com.rcl.nextshiki.logout_retry
import com.rcl.nextshiki.logout_storage_error
import com.rcl.nextshiki.open_link_in_browser
import com.rcl.nextshiki.settings
import com.rcl.nextshiki.components.profilecomponent.mainprofile.LogoutState
import com.rcl.nextshiki.components.profilecomponent.mainprofile.MainProfileComponent
import com.rcl.nextshiki.compose.screens.content.ProfileObject
import com.rcl.nextshiki.compose.stringResource
import com.rcl.nextshiki.compose.resources.Res
import com.rcl.nextshiki.compose.resources.ic_history
import com.rcl.nextshiki.compose.resources.ic_menu
import org.jetbrains.compose.resources.vectorResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainProfileScreen(mainProfileComponent: MainProfileComponent) {
    val vm = mainProfileComponent.vm
    val currentCode by vm.language.localeVar.collectAsState()
    val isAuth by vm.isAuth.collectAsState()
    val mainObject by vm.mainAuthedObject.collectAsState()
    val logoutState by vm.logoutState.collectAsState()
    val snackbarHost = remember { SnackbarHostState() }
    val logoutError = stringResource(SharedRes.strings.logout_storage_error)
    val retry = stringResource(SharedRes.strings.logout_retry)

    LaunchedEffect(logoutState, logoutError, retry) {
        if (logoutState == LogoutState.Failed) {
            val result = snackbarHost.showSnackbar(logoutError, actionLabel = retry, withDismissAction = true)
            if (result == SnackbarResult.ActionPerformed) vm.logout() else vm.dismissLogoutFailure()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHost) }, topBar = {
        CenterAlignedTopAppBar(windowInsets = WindowInsets(0), title = {
            mainObject.nickname?.let {
                Text(
                    text = it, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
        }, actions = {
            ActionBlock(
                isAuth = isAuth,
                copyToClipboard = vm::copyToClipboard,
                navigateToHistory = mainProfileComponent::navigateToHistory,
                url = mainObject.url,
                id = mainObject.id,
                navigateToSettings = mainProfileComponent::navigateToSettings,
                logoutFun = vm::logout,
                logoutEnabled = logoutState != LogoutState.InProgress,
            )
        })
    }) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            if (isAuth) {
                if (mainObject.id != null) {
                    ProfileObject(
                        data = mainObject,
                        friendFun = vm::addToFriends,
                        ignoreFun = vm::ignore,
                        navigateTo = mainProfileComponent::navigateToContent,
                        currentCode = currentCode
                    )
                }
            } else {
                AuthBlock(vm)
            }
        }
    }
}

@Composable
private fun ActionBlock(
    isAuth: Boolean,
    copyToClipboard: (String) -> Unit,
    navigateToHistory: () -> Unit,
    navigateToSettings: () -> Unit,
    logoutFun: () -> Unit,
    logoutEnabled: Boolean,
    url: String?,
    id: Int?,
) {
    if (isAuth) {
        IconButton(onClick = { navigateToHistory() }) {
            Icon(vectorResource(Res.drawable.ic_history), "History navigate icon")
        }
    }
    Column {
        var expanded by remember { mutableStateOf(false) }
        IconButton(onClick = { expanded = !expanded }) {
            Icon(vectorResource(Res.drawable.ic_menu), "Open dropdownMenu")
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            if (!url.isNullOrEmpty()) {
                AuthedBlock(
                    copyToClipboard = copyToClipboard,
                    expandedChange = {
                        expanded = it
                    },
                    url = url,
                    id = id
                )
            }
            DropdownMenuItem(onClick = {
                navigateToSettings()
                expanded = false
            }, text = {
                Text(
                    stringResource(SharedRes.strings.settings)
                )
            })
            if (isAuth) {
                DropdownMenuItem(onClick = {
                    logoutFun()
                    expanded = false
                }, enabled = logoutEnabled, text = {
                    Text(
                        stringResource(SharedRes.strings.logout)
                    )
                })
            }
        }
    }
}

@Composable
private fun AuthedBlock(
    copyToClipboard: (String) -> Unit,
    url: String,
    expandedChange: (Boolean) -> Unit,
    id: Int?
) {
    val urlHandler = LocalUriHandler.current
    DropdownMenuItem(onClick = {
        urlHandler.openUri(url)
        expandedChange(false)
    }, text = {
        Text(
            stringResource(SharedRes.strings.open_link_in_browser)
        )
    })
    DropdownMenuItem(onClick = {
        copyToClipboard(url)
        expandedChange(false)
    },
        text = {
            Text(
                stringResource(SharedRes.strings.copy_link)
            )
        })
    id?.let { profileId ->
        DropdownMenuItem(
            onClick = {
                copyToClipboard(profileId.toString())
                expandedChange(false)
            },
            text = {
                Text(
                    stringResource(SharedRes.strings.copy_id)
                )
            }
        )
    }
}

@Composable
expect fun AuthBlock(viewModel: MainProfileComponent.MainProfileViewModel)
