// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.messages

import app.reseam.patch.klass
import app.reseam.patch.method

private val forwardLimitSetting =
    klass("com.ss.android.ugc.aweme.im.sharepanel.api.experiment.ForwardLimitSetting")

// Each limit reads its own field of the server's forward limit config.
internal val forwardSessionLimit =
    method("forwardSessionLimit") {
        inClass(forwardLimitSetting)
        accesses { name("maxSessionCat1") }
    }

internal val forwardChatsPerSessionLimit =
    method("forwardChatsPerSessionLimit") {
        inClass(forwardLimitSetting)
        accesses { name("maxChatPerSessionCat1") }
    }
