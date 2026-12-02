package com.rcl.nextshiki.app

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.rcl.nextshiki.di.clipboard.IClipboard
import com.rcl.nextshiki.di.settings.ISettingsRepo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.isActive

class AppGraphTest {
    @Test
    fun applicationServicesAreSharedWithinOneGraphAndRootsAreCreatedSeparately() {
        var settingsCreated = 0
        val settingsFactory = SettingsRepositoryFactory {
            settingsCreated++
            EmptySettings()
        }
        val clipboard = object : IClipboard {
            override fun copyToClipboard(str: String) = Unit
        }
        val first = createAppGraph(settingsFactory, clipboard)
        val second = createAppGraph(settingsFactory, clipboard)
        try {
            assertSame(first.repository, first.repository)
            assertSame(first.language, first.language)
            assertSame(first.sessionManager, first.sessionManager)
            assertNotSame(first.sessionManager, second.sessionManager)
            assertNotSame(first.repository, second.repository)
            assertNotSame(first.applicationScope, second.applicationScope)

            val factory = first.rootComponentFactory
            assertNotSame(
                factory.create(DefaultComponentContext(LifecycleRegistry())),
                factory.create(DefaultComponentContext(LifecycleRegistry())),
            )
            assertEquals(2, settingsCreated)
        } finally {
            first.close()
            try {
                assertFalse(first.applicationScope.isActive)
                assertTrue(second.applicationScope.isActive)
            } finally {
                second.close()
            }
        }
    }

    private class EmptySettings : ISettingsRepo {
        override suspend fun getValue(key: String): String? = null
        override suspend fun setValues(vararg values: Pair<String, String?>) = Unit
    }
}
