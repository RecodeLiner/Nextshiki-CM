package com.rcl.nextshiki.compose

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.material3.DynamicMaterialTheme
import com.materialkolor.PaletteStyle

object Theme {
    @Composable
    internal fun AppTheme(
        seedColor: Color,
        paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
        useDarkTheme: Boolean = isSystemInDarkTheme(),
        content: @Composable () -> Unit
    ) {
        DynamicMaterialTheme(
            animate = true,
            seedColor = seedColor,
            isDark = useDarkTheme,
            specVersion = ColorSpec.SpecVersion.SPEC_2021,
            style = paletteStyle,
        ) {
            Surface(content = content)
        }
    }
}