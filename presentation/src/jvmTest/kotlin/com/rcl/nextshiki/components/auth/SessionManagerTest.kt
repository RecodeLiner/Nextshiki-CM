package com.rcl.nextshiki.components.auth

import com.rcl.nextshiki.di.ShikimoriSession
import com.rcl.nextshiki.di.settings.ISettingsRepo
import com.rcl.nextshiki.models.currentuser.TokenModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

class SessionManagerTest {
    @Test
    fun concurrentRestoresShareOneExchangeAndQueuedSignOutWins() = runBlocking {
        withTimeout(5_000) {
            val applicationScope = CoroutineScope(coroutineContext.minusKey(Job) + SupervisorJob())
            val session = ShikimoriSession()
            val settings = TestSettings("stored-refresh")
            val networkResult = CompletableDeferred<TokenModel>()
            val revoked = mutableListOf<String>()
            var exchanges = 0
            try {
                val manager = SessionManager(
                    applicationScope,
                    session,
                    settings,
                    exchangeToken = { code, isFirst ->
                        assertEquals("stored-refresh", code)
                        assertFalse(isFirst)
                        exchanges++
                        networkResult.await()
                    },
                    revokeToken = { revoked.add(it) },
                )
                val restore = manager.restoreIfNeeded()
                manager.restoreIfNeeded().join()
                assertEquals(1, exchanges)

                val logout = manager.signOut()
                networkResult.complete(TokenModel(accessToken = "access", refreshToken = "rotated-refresh"))
                restore.join()
                assertTrue(logout.await())
                manager.restoreIfNeeded().join()

                assertEquals(listOf("access"), revoked)
                assertEquals(1, exchanges)
                assertNull(session.token)
                assertNull(settings.getValue("refCode"))
            } finally {
                applicationScope.cancel()
            }
        }
    }

    @Test
    fun cancellingTheScreenWaitKeepsSignInAlive() = runBlocking {
        withTimeout(5_000) {
            val applicationScope = CoroutineScope(coroutineContext.minusKey(Job) + SupervisorJob())
            val session = ShikimoriSession()
            val settings = TestSettings()
            val networkResult = CompletableDeferred<TokenModel>()
            try {
                val manager = SessionManager(
                    applicationScope,
                    session,
                    settings,
                    exchangeToken = { code, isFirst ->
                        assertEquals("code", code)
                        assertTrue(isFirst)
                        networkResult.await()
                    },
                    revokeToken = {},
                )
                val screenWait = launch(start = CoroutineStart.UNDISPATCHED) {
                    manager.signIn("code").await()
                }
                screenWait.cancelAndJoin()
                networkResult.complete(TokenModel(accessToken = "access", refreshToken = "refresh"))

                assertEquals("access", session.authenticationToken.first { it != null })
                assertEquals("refresh", settings.getValue("refCode"))
            } finally {
                applicationScope.cancel()
            }
        }
    }

    @Test
    fun failedStorageDeletionKeepsTheSessionAndCanBeRetried() = runBlocking {
        withTimeout(5_000) {
            val applicationScope = CoroutineScope(coroutineContext.minusKey(Job) + SupervisorJob())
            val session = ShikimoriSession().apply { signIn("access", null) }
            val settings = TestSettings("stored-refresh").apply { failWrites = true }
            val revoked = mutableListOf<String>()
            try {
                val manager = SessionManager(
                    applicationScope,
                    session,
                    settings,
                    exchangeToken = { _, _ -> error("An active session does not need restoration") },
                    revokeToken = { revoked.add(it) },
                )

                assertFalse(manager.signOut().await())
                assertEquals("access", session.token)
                assertEquals("stored-refresh", settings.getValue("refCode"))
                assertTrue(revoked.isEmpty())

                settings.failWrites = false
                assertTrue(manager.signOut().await())
                assertNull(session.token)
                assertNull(settings.getValue("refCode"))
                assertEquals(listOf("access"), revoked)
            } finally {
                applicationScope.cancel()
            }
        }
    }

    private class TestSettings(refreshToken: String? = null) : ISettingsRepo {
        private val values = mutableMapOf<String, String?>("refCode" to refreshToken)
        var failWrites = false

        override suspend fun getValue(key: String): String? = values[key]

        override suspend fun setValues(vararg values: Pair<String, String?>) {
            check(!failWrites) { "Settings storage is locked" }
            this.values.putAll(values)
        }
    }
}
