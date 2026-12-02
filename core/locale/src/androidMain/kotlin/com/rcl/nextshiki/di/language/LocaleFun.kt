package com.rcl.nextshiki.di.language

import android.content.res.Resources

actual fun getCurrentLanguage(): String = Resources.getSystem().configuration.locales[0].language
