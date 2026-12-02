package com.rcl.nextshiki.di.clipboard

import android.content.ClipData
import android.content.ClipboardManager

class ClipboardImpl(private val clipboardManager: ClipboardManager) : IClipboard {
    override fun copyToClipboard(str: String) {
        val clip = ClipData.newPlainText("label", str)
        clipboardManager.setPrimaryClip(clip)
    }
}
