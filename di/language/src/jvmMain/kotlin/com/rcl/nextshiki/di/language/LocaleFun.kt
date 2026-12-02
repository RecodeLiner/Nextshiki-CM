package com.rcl.nextshiki.di.language

import java.util.Locale

actual fun getCurrentLanguage(): String = Locale.getDefault(Locale.Category.DISPLAY).language
