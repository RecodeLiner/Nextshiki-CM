package com.rcl.nextshiki.di.clipboard

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

class ClipboardImpl : IClipboard {
    override fun copyToClipboard(str: String) {
        val selection = StringSelection(str)
        Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, selection)
    }
}
