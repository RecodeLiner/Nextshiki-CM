package com.rcl.nextshiki.components.profilecomponent.mainprofile

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.ProfileScreenConfiguration.ProfileHistoryConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.ProfileScreenConfiguration.SettingsProfileConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.SearchScreenConfiguration.SearchedElementConfiguration
import com.rcl.nextshiki.components.auth.SessionManager
import com.rcl.nextshiki.di.KtorRepository
import com.rcl.nextshiki.di.ShikimoriSession
import com.rcl.nextshiki.di.clipboard.IClipboard
import com.rcl.nextshiki.di.language.LanguageRepo
import com.rcl.nextshiki.models.searchobject.SearchCardModel
import com.rcl.nextshiki.domain.search.SearchType
import com.rcl.nextshiki.models.searchobject.users.UserObject
import io.github.aakira.napier.Napier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LogoutState { Idle, InProgress, Failed }

class MainProfileComponent(
    private val openDetail: (RootComponent.TopLevelConfiguration) -> Unit,
    private val context: ComponentContext,
    repository: KtorRepository,
    language: LanguageRepo,
    sessionManager: SessionManager,
    session: ShikimoriSession,
    clipboard: IClipboard,
) : ComponentContext by context {

    val vm = instanceKeeper.getOrCreate("MainProfileViewModel") {
        MainProfileViewModel(repository, language, sessionManager, session, clipboard)
    }

    class MainProfileViewModel(
        private val ktorRepository: KtorRepository,
        val language: LanguageRepo,
        private val sessionManager: SessionManager,
        session: ShikimoriSession,
        private val clipboard: IClipboard,
    ) : InstanceKeeper.Instance {
        private val requestErrorHandler = CoroutineExceptionHandler { _, _ ->
            Napier.w("Could not complete the Shikimori profile request")
        }
        private val coroutine = CoroutineScope(SupervisorJob() + Dispatchers.Main + requestErrorHandler)
        val isAuth = MutableStateFlow(false)
        val id = MutableStateFlow(0)
        val mainAuthedObject = MutableStateFlow(UserObject())
        private val mutableLogoutState = MutableStateFlow(LogoutState.Idle)
        val logoutState = mutableLogoutState.asStateFlow()

        init {
            coroutine.launch {
                session.authenticationToken.collectLatest { token ->
                    if (token == null) {
                        clearProfile()
                    } else {
                        try {
                            loadUser()
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            clearProfile()
                        }
                    }
                }
            }
        }

        private suspend fun loadUser() {
            val userId = ktorRepository.getCurrentUser()?.id ?: return
            val locale = language.getCurrentCode()
            id.value = userId
            val user = ktorRepository.getUserById(userId.toString(), isNickname = false, locale = locale)
            mainAuthedObject.value = user.copy(friendsList = ktorRepository.getFriendList(userId, locale = locale))
            isAuth.value = true
        }

        fun copyToClipboard(text: String) = clipboard.copyToClipboard(text)

        fun addToFriends(isFriends: Boolean) {
            coroutine.launch {
                ktorRepository.friends(isAdd = isFriends, id = id.value)
                mainAuthedObject.value = mainAuthedObject.value.copy(inFriends = isFriends)
            }
        }

        fun ignore(isIgnore: Boolean) {
            coroutine.launch {
                ktorRepository.ignore(isIgnore = isIgnore, id = id.value)
                mainAuthedObject.value = mainAuthedObject.value.copy(isIgnored = isIgnore)
            }
        }

        suspend fun signIn(code: String): Boolean = sessionManager.signIn(code).await()

        fun logout() {
            if (mutableLogoutState.value == LogoutState.InProgress) return
            mutableLogoutState.value = LogoutState.InProgress
            val signOut = sessionManager.signOut()
            coroutine.launch {
                mutableLogoutState.value = if (signOut.await()) LogoutState.Idle else LogoutState.Failed
            }
        }

        fun dismissLogoutFailure() {
            mutableLogoutState.compareAndSet(LogoutState.Failed, LogoutState.Idle)
        }

        private fun clearProfile() {
            isAuth.value = false
            id.value = 0
            mainAuthedObject.value = UserObject()
        }

        override fun onDestroy() = coroutine.cancel()
    }

    fun navigateToContent(searchCardModel: SearchCardModel, contentType: SearchType) {
        openDetail(
            SearchedElementConfiguration(
                cardModel = searchCardModel,
                contentType = contentType
            )
        )
    }

    fun navigateToSettings() {
        openDetail(SettingsProfileConfiguration)
    }

    fun navigateToHistory() {
        openDetail(ProfileHistoryConfiguration)
    }
}
