// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.metaai

import app.reseam.instagram.settings.MetaAiSettings
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patches.instagram.core.USER_SESSION

internal fun hideMetaAiInPosts() = gate(MetaAiSettings.hideInPosts) {
    postMenuMetaAi.alwaysReturnNull()
    isMetaAiShareTarget.after { capture("isMetaAi").assign(bool(false)) }
}

private val postMenuMetaAiStoreOf = method("postMenuMetaAiStoreOf") {
    inClass(klass("postMenuMetaAiStore") { strings("IGMetaAIDiscoveryMenuQuery") })
    params(USER_SESSION)
}

// Builds the post menu's "About this post" summary and "Ask Meta AI" box; every caller skips a null block.
private val postMenuMetaAi = method("postMenuMetaAi") {
    calls(postMenuMetaAiStoreOf)
    param(0, USER_SESSION)
    param(1, Type.String)
}

private val shareSheetTargets = method("shareSheetTargets") {
    strings("meta_ai", "whatsapp")
    returns(Type.ArrayList)
}

private val isMetaAiShareTarget = shareSheetTargets
    .point { string("meta_ai"); then(within = 2) { resultOf(Type.Boolean) } }
    .captureAs("isMetaAi", Type.Boolean)
