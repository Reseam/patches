// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.method

// Reads the server switch for Tako (search_chatgpt_bot_enable), which every Tako entrance checks.
// It first reports the switch's disable experiment through this protocol.
internal val takoEnabled =
    method("takoEnabled") {
        calls { owner("com.ss.android.ugc.aweme.tako.experiment.ITakoDisableDiffProtocol") }
        returns(Type.Boolean)
    }
