package com.rcl.nextshiki.compose

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.compose.Theme.AppTheme

@Composable
fun App(
    rootComponent: RootComponent,
    seedColor: Color = MaterialTheme.colorScheme.primary,
    verticalFold: IntRect? = null,
) {
    AppTheme(
        seedColor = seedColor
    ) {
        RootComponentImpl(rootComponent, verticalFold)
    }
}

@Composable
fun RootComponentImpl(rootComponent: RootComponent, verticalFold: IntRect? = null) {
    LocalizedContent(rootComponent.vm.languageRepo) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            AdaptiveNavigation(
                rootComponent = rootComponent,
                compact = maxWidth < 600.dp,
                drawer = maxWidth >= 1200.dp,
                windowWidth = maxWidth,
                verticalFold = verticalFold,
            )
        }
    }
}
