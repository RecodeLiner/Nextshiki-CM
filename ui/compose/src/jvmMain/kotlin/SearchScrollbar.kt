package com.rcl.nextshiki.compose.screens

import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal actual fun SearchScrollbar(state: LazyGridState, modifier: Modifier) {
    if (state.canScrollBackward || state.canScrollForward) {
        val thumbColor = MaterialTheme.colorScheme.onSurfaceVariant
        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(state),
            modifier = modifier,
            style = LocalScrollbarStyle.current.copy(
                unhoverColor = thumbColor.copy(alpha = 0.45f),
                hoverColor = thumbColor.copy(alpha = 0.8f),
            ),
        )
    }
}
