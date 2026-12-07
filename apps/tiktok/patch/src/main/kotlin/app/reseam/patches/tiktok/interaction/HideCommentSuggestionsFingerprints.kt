// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

private const val KEYBOARD = "com.ss.android.ugc.aweme.comment.keyboard.keyboardv2.refactor"

// The assem's only boolean setter shows or hides the sticker suggestions row.
internal val stickerRowVisible =
    method("stickerRowVisible") {
        inClass(klass("$KEYBOARD.TypingStickerRecommendAssem"))
        params(Type.Boolean)
    }

// The trigger's only boolean check decides whether the emoji strip opens.
internal val emojiStripEnabled =
    method("emojiStripEnabled") {
        inClass(klass("$KEYBOARD.ExposedEmojiPanelTrigger"))
        returns(Type.Boolean)
    }
