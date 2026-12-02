package com.rcl.nextshiki.di

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class ShikimoriSession {
    private data class Credentials(val token: String, val scope: String?)

    private val credentials = MutableStateFlow<Credentials?>(null)
    val token: String? get() = credentials.value?.token
    val authenticationToken = credentials.map { it?.token }.distinctUntilChanged()

    fun signIn(token: String, scope: String?) {
        credentials.value = Credentials(token, scope)
    }

    fun clear() {
        credentials.value = null
    }
}
