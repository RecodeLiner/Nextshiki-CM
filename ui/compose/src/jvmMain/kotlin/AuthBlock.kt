package com.rcl.nextshiki.compose.screens

import Nextshiki.resources.BuildConfig.CLIENT_ID_DESK
import Nextshiki.resources.BuildConfig.DOMAIN
import Nextshiki.resources.BuildConfig.REDIRECT_URI_DESK
import Nextshiki.resources.BuildConfig.SCOPE_DESK
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment.Companion.Center
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.rcl.nextshiki.SharedRes
import com.rcl.nextshiki.login
import com.rcl.nextshiki.login_in_browser
import com.rcl.nextshiki.not_logged_in
import com.rcl.nextshiki.components.profilecomponent.mainprofile.MainProfileComponent
import com.rcl.nextshiki.compose.stringResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
actual fun AuthBlock(viewModel: MainProfileComponent.MainProfileViewModel) {
    val linkHandler = LocalUriHandler.current
    var isError by mutableStateOf(false)
    var enteredText by remember { mutableStateOf("") }
    val responseType = "code"
    val url =
        "$DOMAIN/oauth/authorize?client_id=$CLIENT_ID_DESK&redirect_uri=${
            REDIRECT_URI_DESK.replace(
                ":",
                "%3A"
            ).replace("/", "%2F")
        }&response_type=${responseType}&scope=$SCOPE_DESK"
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.align(Center)) {
            Text(
                text = stringResource(SharedRes.strings.not_logged_in)
            )
            OutlinedTextField(
                modifier = Modifier.padding(top = 10.dp),
                isError = isError,
                value = enteredText,
                onValueChange = {
                    enteredText = if (it.endsWith("\n")) {
                        it.dropLast(1)
                    } else {
                        it
                    }
                }
            )
            Button(
                modifier = Modifier.padding(top = 10.dp),
                onClick = {
                    linkHandler.openUri(url)
                }
            ) {
                Text(
                    text = stringResource(SharedRes.strings.login_in_browser)
                )
            }
            DesktopLoginButton(
                code = enteredText,
                errorUpdate = { isError = it },
                signIn = viewModel::signIn,
            )
        }
    }
}

@Composable
private fun DesktopLoginButton(
    errorUpdate: (Boolean) -> Unit,
    signIn: suspend (String) -> Boolean,
    code: String
) {
    val coroutine = rememberCoroutineScope()
    Button(
        modifier = Modifier.padding(top = 10.dp),
        onClick = {
            coroutine.launch {
                if (!signIn(code)) {
                    errorUpdate(true)
                    delay(1500)
                    errorUpdate(false)
                }
            }
        }
    ) {
        Text(
            text = stringResource(SharedRes.strings.login)
        )
    }
}