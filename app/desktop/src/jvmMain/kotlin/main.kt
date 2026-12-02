import Nextshiki.resources.BuildConfig.APP_NAME
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.extensions.compose.lifecycle.LifecycleController
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.rcl.nextshiki.SharedRes
import com.rcl.nextshiki.app.close
import com.rcl.nextshiki.app.createAppGraph
import com.rcl.nextshiki.icon
import com.rcl.nextshiki.components.setupNapier
import com.rcl.nextshiki.compose.App
import com.rcl.nextshiki.di.clipboard.ClipboardImpl
import com.rcl.nextshiki.di.settings.createSettingsRepository
import dev.icerock.moko.resources.compose.painterResource

fun main() {
    setupNapier()
    val graph = createAppGraph(::createSettingsRepository, ClipboardImpl())
    try {
        application(exitProcessOnExit = false) {
            val lifecycle = remember { LifecycleRegistry() }
            val root = remember { graph.rootComponentFactory.create(DefaultComponentContext(lifecycle)) }
            val windowState = rememberWindowState(width = 1040.dp, height = 740.dp)
            LifecycleController(lifecycle, windowState)

            Window(
                onCloseRequest = ::exitApplication,
                title = APP_NAME,
                state = windowState,
                icon = painterResource(SharedRes.images.icon),
                onKeyEvent = { event ->
                    val navigateBack = event.key == Key.Escape && event.type == KeyEventType.KeyUp &&
                        root.childStack.value.backStack.isNotEmpty()
                    if (navigateBack) root.onBack()
                    navigateBack
                },
            ) {
                App(rootComponent = root, seedColor = Color(0xFFEF648D))
            }
        }
    } finally {
        graph.close()
    }
}
