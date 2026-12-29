// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.interaction

import app.reseam.instagram.feed.bindings.RepostBubbles
import app.reseam.instagram.settings.AppearanceSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.INTEGER
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val hideReposts = patch(InstagramPatchStrings.hideReposts) {
    description(InstagramPatchStrings.hideRepostsDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Appearance, InstagramStrings.sectionAppearance, AppearanceSettings.hideReposts))

    execute {
        RepostBubbles.type.implement { returnValue(param(0).cast(bubbleType.owner).call(bubbleType)) }
        gate(AppearanceSettings.hideReposts) {
            bubbleItems.after { returnValue(RepostBubbles.withoutReposts(result)) }
        }
    }
}

private val friendBubbles = method("friendBubbles") {
    strings("floating_context", "feed_timeline_fan_club", "feed_contextual_chain")
}

private val bubbleSource get() = klass(friendBubbles.parameterTypes[3])

private val bubbleItems = method("bubbleItems") {
    inClass(bubbleSource)
    params()
    returns(Type.List)
}

private val bubbleType = method("bubbleMix") {
    inClass(bubbleSource)
    params()
    returns(INTEGER)
}.point { invokeVirtual { name("ordinal") } }
    .writer(0)
    .previous { invokeInterface { params() } }
    .callee("bubbleType")
