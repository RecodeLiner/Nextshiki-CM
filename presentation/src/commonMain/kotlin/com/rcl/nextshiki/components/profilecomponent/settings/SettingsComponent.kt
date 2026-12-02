package com.rcl.nextshiki.components.profilecomponent.settings

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.pop
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.di.ShikimoriSession
import com.rcl.nextshiki.di.clipboard.IClipboard

class SettingsComponent(
    context: ComponentContext,
    val navigator: StackNavigation<RootComponent.TopLevelConfiguration>,
    private val clipboard: IClipboard,
    private val session: ShikimoriSession,
) : ComponentContext by context {
    fun returnToProfile() {
        navigator.pop()
    }

    fun copyTokenToClipboard() {
        session.token?.let(clipboard::copyToClipboard)
    }

    fun copyToClipboard(text: String) {
        clipboard.copyToClipboard(text)
    }
}
