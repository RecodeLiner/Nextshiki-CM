package com.rcl.nextshiki.components.profilecomponent.mainprofile

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.rcl.nextshiki.components.RootComponent
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.ProfileScreenConfiguration.ProfileHistoryConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.ProfileScreenConfiguration.SettingsProfileConfiguration
import com.rcl.nextshiki.components.RootComponent.TopLevelConfiguration.SearchScreenConfiguration.SearchedElementConfiguration
import com.rcl.nextshiki.di.KtorRepository
import com.rcl.nextshiki.di.RepositoryModule
import com.rcl.nextshiki.di.language.LanguageModule
import com.rcl.nextshiki.di.language.LanguageRepo
import com.rcl.nextshiki.di.settings.ISettingsRepo
import com.rcl.nextshiki.di.settings.SettingsModuleObject
import com.rcl.nextshiki.models.searchobject.SearchCardModel
import com.rcl.nextshiki.models.searchobject.SearchType
import com.rcl.nextshiki.models.searchobject.users.UserObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainProfileComponent(
    private val openDetail: (RootComponent.TopLevelConfiguration) -> Unit,
    private val context: ComponentContext,
) : ComponentContext by context {

    val vm = instanceKeeper.getOrCreate { MainProfileViewModel() }

    class MainProfileViewModel : InstanceKeeper.Instance {
        private val coroutine = CoroutineScope(Dispatchers.Main)
        val language: LanguageRepo = LanguageModule.langRepo
        val settings: ISettingsRepo = SettingsModuleObject.settingsImpl
        val ktorRepository: KtorRepository = RepositoryModule.getKtorRepository()
        val isAuth = MutableStateFlow(false)
        val id = MutableStateFlow(0)
        val mainAuthedObject = MutableStateFlow(UserObject())

        init {
            coroutine.launch {
                RepositoryModule.authenticationToken.collectLatest { token ->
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
            settings.setValues("id" to userId.toString())
            id.value = userId
            val user = ktorRepository.getUserById(userId.toString(), isNickname = false, locale = locale)
            mainAuthedObject.value = user.copy(friendsList = ktorRepository.getFriendList(userId, locale = locale))
            isAuth.value = true
        }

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

        fun logout() {
            val token = RepositoryModule.token
            RepositoryModule.scope = null
            RepositoryModule.token = null
            clearProfile()
            coroutine.launch {
                settings.setValues("id" to null, "refCode" to null, "authCode" to null)
                if (token != null) {
                    try {
                        ktorRepository.signOut(token)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        // Local sign-out also works offline.
                    }
                }
            }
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
