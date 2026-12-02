package com.rcl.nextshiki.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

@Composable
fun AdaptiveRow(vararg rowList: LazyListScope.() -> Unit) {
    if (LocalWindowInfo.current.containerDpSize.width < 600.dp) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            rowList.forEach { content -> content() }
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            rowList.forEach { content ->
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    content = content,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
