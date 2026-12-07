// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

internal val takoButtonVisibility =
    method("takoVisibility") {
        inClass(klass("com.ss.android.ugc.aweme.feed.assem.tikbot.TakoAssem"))
        strings("right_container_chat_gpt")
        params(Type.Boolean)
    }
