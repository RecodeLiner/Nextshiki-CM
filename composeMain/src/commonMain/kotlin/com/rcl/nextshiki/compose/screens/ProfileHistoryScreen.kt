package com.rcl.nextshiki.compose.screens

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.rcl.nextshiki.SharedRes
import com.rcl.nextshiki.history_page
import com.rcl.nextshiki.components.profilecomponent.historypage.ProfileHistoryComponent
import com.rcl.nextshiki.compose.stringResource
import com.rcl.nextshiki.compose.resources.Res
import com.rcl.nextshiki.compose.resources.ic_arrow_back
import org.jetbrains.compose.resources.vectorResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileHistoryScreen(profileHistoryComponent: ProfileHistoryComponent) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                windowInsets = WindowInsets(0),
                navigationIcon = {
                    IconButton(
                        onClick = profileHistoryComponent::navigateBack
                    ) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_arrow_back),
                            contentDescription = "Back Icon"
                        )
                    }
                },
                title = {
                    Text(text = stringResource(SharedRes.strings.history_page))
                }
            )
        }
    ) {

    }
}