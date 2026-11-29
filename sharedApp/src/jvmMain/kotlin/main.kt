import Nextshiki.resources.BuildConfig.APP_NAME
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.extensions.compose.lifecycle.LifecycleController
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.rcl.nextshiki.SharedRes
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.components.setupNapier
import com.rcl.nextshiki.compose.App
import dev.icerock.moko.resources.compose.painterResource

fun main() {
    setupNapier()
    application {
        val lifecycle = remember { LifecycleRegistry() }
        val root = remember { RootComponent(DefaultComponentContext(lifecycle)) }
        val windowState = rememberWindowState(width = 800.dp, height = 600.dp)
        LifecycleController(lifecycle, windowState)

        Window(
            onCloseRequest = ::exitApplication,
            title = APP_NAME,
            state = windowState,
            icon = painterResource(SharedRes.images.icon),
        ) {
            App(rootComponent = root, seedColor = Color(0xFFEF648D))
        }
    }
}
