package com.rcl.nextshiki.components.auth

import com.rcl.nextshiki.di.ShikimoriSession
import com.rcl.nextshiki.di.settings.ISettingsRepo
import com.rcl.nextshiki.models.currentuser.TokenModel
import io.github.aakira.napier.Napier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SessionManager(
    private val scope: CoroutineScope,
    private val session: ShikimoriSession,
    private val settings: ISettingsRepo,
    private val exchangeToken: suspend (code: String, isFirst: Boolean) -> TokenModel,
    private val revokeToken: suspend (String) -> Unit,
) {
    private val operations = Mutex()
    private var allowRestore = true

    fun restoreIfNeeded(): Job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
        ensureActive()
        if (!operations.tryLock()) return@launch
        try {
            if (!allowRestore || session.token != null) return@launch
            attempt("Could not restore the Shikimori session") {
                val refreshToken = settings.getValue("refCode")
                    ?.takeUnless { it.isBlank() || it == "null" } ?: return@attempt false
                val token = exchangeToken(refreshToken, false)
                val accessToken = token.accessToken ?: return@attempt false
                if (token.error != null) return@attempt false

                token.refreshToken?.let { saveSession("refCode" to it) }
                session.signIn(accessToken, token.scope)
                true
            }
        } finally {
            operations.unlock()
        }
    }

    fun signIn(code: String): Deferred<Boolean> = scope.async(start = CoroutineStart.UNDISPATCHED) {
        ensureActive()
        operations.withLock {
            attempt("Could not sign in to Shikimori") {
                val token = exchangeToken(code, true)
                val accessToken = token.accessToken ?: return@attempt false
                if (token.error != null) return@attempt false

                saveSession("authCode" to code, "refCode" to token.refreshToken)
                session.signIn(accessToken, token.scope)
                true
            }
        }
    }

    fun signOut(): Deferred<Boolean> = scope.async(start = CoroutineStart.UNDISPATCHED) {
        ensureActive()
        operations.withLock {
            if (!saveSession("id" to null, "refCode" to null, "authCode" to null)) {
                return@withLock false
            }
            allowRestore = false
            val accessToken = session.token
            session.clear()
            if (accessToken != null) {
                try {
                    revokeToken(accessToken)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Local sign-out also works offline.
                }
            }
            true
        }
    }

    private suspend fun saveSession(vararg values: Pair<String, String?>): Boolean =
        attempt("Could not update the stored Shikimori session") {
            settings.setValues(*values)
            true
        }

    private inline fun attempt(message: String, exchange: () -> Boolean): Boolean = try {
        exchange()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        Napier.w(message)
        false
    }
}
