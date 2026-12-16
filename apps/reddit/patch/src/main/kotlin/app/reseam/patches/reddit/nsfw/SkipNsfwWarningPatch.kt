// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.nsfw

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.patches.reddit.core.objectInstance
import app.reseam.reddit.settings.RedditSettings
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.reddit.settings.RedditStrings

private const val FUNCTION0 = "kotlin.jvm.functions.Function0"

val skipNsfwWarning = patch(RedditPatchStrings.skipNsfwWarning) {
    description(RedditPatchStrings.skipNsfwWarningDescription)
    compatibleWith(REDDIT)
    settings(redditSettings, section(RedditStrings.sectionCommunities, RedditSettings.skipNsfwWarning))

    execute {
        gate(RedditSettings.skipNsfwWarning) {
            showNsfwWarning.before {
                param(0).callInterface(FUNCTION0, "invoke", "()Ljava/lang/Object;")
                returnVoid()
            }
            communityRoadblock.point { field { type(nsfwConfirmation.descriptor) } }.before { returnValue(staticField(allowed)) }
        }
    }
}

// Posts and profiles show the warning through this delegate; a community asks for its roadblock first.
private val showNsfwWarning = method("showNsfwWarning") {
    inClass(klass("nsfwAlertDelegate") { strings("NsfwAlertDialogScreenDelegate") })
    returns(Type.Void)
    paramCount(2)
    param(0, FUNCTION0)
}

private val communityRoadblock = method("communityRoadblock") {
    inClass(klass("com.reddit.screens.pager.v2.SubredditPagerViewModel"))
    returns(roadblock)
}
private val roadblock: String get() = nsfwConfirmation.classDef.interfaces.single()
private val nsfwConfirmation = klass("nsfwConfirmation") { strings("NsfwConfirmation") }
private val allowed = objectInstance("allowed", klass("allowed") { strings("Allowed"); implements(roadblock) })
