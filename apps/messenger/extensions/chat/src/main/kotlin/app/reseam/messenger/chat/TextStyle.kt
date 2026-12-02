// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.messenger.chat

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import app.reseam.runtime.Export

// Unicode's mathematical letters, which every phone can show; screen readers may read them oddly.
private const val BOLD_UPPER = 0x1D400
private const val BOLD_LOWER = 0x1D41A
private const val BOLD_DIGIT = 0x1D7CE
private const val ITALIC_UPPER = 0x1D434
private const val ITALIC_LOWER = 0x1D44E
// Unicode keeps the italic small h at the Planck constant instead of in the italic block.
private const val ITALIC_SMALL_H = 0x210E

/** Text selection menu actions that restyle the selected text in place. */
abstract class TextStyleActivity : Activity() {
    abstract fun style(char: Char): String

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
        if (text != null && !intent.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, false)) {
            setResult(RESULT_OK, Intent().putExtra(Intent.EXTRA_PROCESS_TEXT, text.map(::style).joinToString("")))
        }
        finish()
    }
}

@Export
class BoldText : TextStyleActivity() {
    override fun style(char: Char) = when (char) {
        in 'A'..'Z' -> String(Character.toChars(BOLD_UPPER + (char - 'A')))
        in 'a'..'z' -> String(Character.toChars(BOLD_LOWER + (char - 'a')))
        in '0'..'9' -> String(Character.toChars(BOLD_DIGIT + (char - '0')))
        else -> char.toString()
    }
}

@Export
class ItalicText : TextStyleActivity() {
    override fun style(char: Char) = when (char) {
        'h' -> String(Character.toChars(ITALIC_SMALL_H))
        in 'A'..'Z' -> String(Character.toChars(ITALIC_UPPER + (char - 'A')))
        in 'a'..'z' -> String(Character.toChars(ITALIC_LOWER + (char - 'a')))
        else -> char.toString()
    }
}
