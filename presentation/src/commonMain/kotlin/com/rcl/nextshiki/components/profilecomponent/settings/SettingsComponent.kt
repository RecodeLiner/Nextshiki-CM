package com.rcl.nextshiki.components.profilecomponent.settings

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.di.clipboard.ClipboardImpl
import com.rcl.nextshiki.di.clipboard.IClipboard

class SettingsComponent(
    context: ComponentContext,
    val navigator: StackNavigation<RootComponent.TopLevelConfiguration>
) : ComponentContext by context {
    val vm = instanceKeeper.getOrCreate { SettingsViewModel() }

    fun returnToProfile() {
        navigator.pop()
    }

    class SettingsViewModel : InstanceKeeper.Instance {
        private val clipboard: IClipboard = ClipboardImpl()

        fun copyToClipboard(text: String) {
            clipboard.copyToClipboard(text)
        }
    }
}