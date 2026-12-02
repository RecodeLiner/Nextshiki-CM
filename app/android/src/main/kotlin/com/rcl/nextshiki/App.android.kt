package com.rcl.nextshiki

import Nextshiki.resources.BuildConfig.CLIENT_ID
import Nextshiki.resources.BuildConfig.CLIENT_SECRET
import Nextshiki.resources.BuildConfig.DOMAIN
import Nextshiki.resources.BuildConfig.REDIRECT_URI
import android.app.Application
import android.app.LocaleManager
import android.app.assist.AssistContent
import android.content.ClipboardManager
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Build.VERSION
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntRect
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.arkivanov.decompose.retainedComponent
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.components.setupNapier
import com.rcl.nextshiki.compose.App
import com.rcl.nextshiki.di.KtorRepository
import com.rcl.nextshiki.di.RepositoryModule
import com.rcl.nextshiki.di.clipboard.ClipboardImpl
import com.rcl.nextshiki.di.language.LanguageModule
import com.rcl.nextshiki.di.settings.ISettingsRepo
import com.rcl.nextshiki.di.settings.SettingsStorageException
import com.rcl.nextshiki.di.settings.SettingsModuleObject
import com.rcl.nextshiki.di.settings.initializeSettings
import kotlinx.coroutines.launch

class AndroidApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initializeSettings(this)
        refreshSystemLanguage()
        setupNapier()
        ClipboardImpl.clipboardManager = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshSystemLanguage()
    }

    private fun refreshSystemLanguage() {
        val language = LanguageModule.langRepo
        val systemLanguage = if (VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getSystemService(LocaleManager::class.java)?.systemLocales?.get(0)?.language
        } else null
        if (systemLanguage == null) language.refreshSystemLanguage()
        else language.refreshSystemLanguage(systemLanguage)
    }
}

class AppActivity : ComponentActivity() {
    private lateinit var component: RootComponent
    private val ktorRepository: KtorRepository = RepositoryModule.getKtorRepository()
    private val settings: ISettingsRepo = SettingsModuleObject.settingsImpl

    private val currentLink = mutableStateOf<String?>(null)

    override fun onProvideAssistContent(outContent: AssistContent?) {
        super.onProvideAssistContent(outContent)
        outContent?.webUri = if (currentLink.value == null) {
            null
        } else {
            Uri.parse(currentLink.value)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        component = retainedComponent {
            RootComponent(it)
        }
        if (savedInstanceState == null) intent?.let(::handleIntent)
        setContent {
            val windowLayout by remember {
                WindowInfoTracker.getOrCreate(this).windowLayoutInfo(this)
            }.collectAsState(initial = null)
            val foldBounds = windowLayout?.displayFeatures?.firstOrNull {
                it is FoldingFeature && it.orientation == FoldingFeature.Orientation.VERTICAL
            }?.bounds
            App(
                component, seedColor = if (VERSION.SDK_INT > Build.VERSION_CODES.S) {
                    dynamicDarkColorScheme(this).primary
                } else {
                    Color.Blue
                },
                verticalFold = foldBounds?.let { IntRect(it.left, it.top, it.right, it.bottom) },
            )
            val stateFlow by component.currentLink.collectAsState()
            LaunchedEffect(stateFlow) {
                currentLink.value = stateFlow
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        val data = intent.data ?: return
        if (data.scheme == "nextshiki" && data.host == "shiki-auth") {
            val code = data.getQueryParameter("code") ?: return
            lifecycleScope.launch { handleAuthCode(code) }
        } else {
            component.vm.deepLinkHandler(getLink(data.toString()))
        }
    }

    private fun getLink(rawLink: String): String {
        if (rawLink.length > DOMAIN.length) {
            val splittedLink = rawLink.split("/")
            val stringBuilder = StringBuilder(splittedLink[3])
            for (i in 4 until splittedLink.size) {
                stringBuilder.append("/").append(splittedLink[i])
            }
            return stringBuilder.toString()
        }
        return ""
    }

    private suspend fun handleAuthCode(code: String) {
        val token = ktorRepository.getToken(
            isFirst = true,
            code = code,
            clientID = CLIENT_ID,
            clientSecret = CLIENT_SECRET,
            redirectUri = REDIRECT_URI
        )
        if (token.error == null && token.accessToken != null) {
            try {
                settings.setValues("authCode" to code, "refCode" to token.refreshToken)
            } catch (_: SettingsStorageException) {
                android.util.Log.w("Nextshiki", "Could not save the Shikimori session")
            }
            RepositoryModule.scope = token.scope
            RepositoryModule.token = token.accessToken
        }
    }
}
