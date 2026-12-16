// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.inbox

import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method

private const val AWEME = "com.ss.android.ugc.aweme"

internal fun sectionEnabled(injector: String) = klass("$AWEME.$injector").method("enable")

// A chat row's right-side options. Without unread messages, showCameraIcon puts a camera there;
// the constructor and this setter are the only places that set it.
internal val chatCameraIconSetter = method("chatCameraIconSetter") { name("setShowCameraIcon") }

internal val chatCameraIconConstructor =
    method("chatCameraIconConstructor") {
        name("<init>")
        accesses { name("showCameraIcon") }
    }

internal val showChatCameraIcon = chatCameraIconConstructor.field { name("showCameraIcon") }
