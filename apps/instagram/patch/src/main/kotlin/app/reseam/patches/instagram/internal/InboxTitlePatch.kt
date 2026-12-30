// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.internal

import app.reseam.instagram.inbox.bindings.InboxTitle
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.resourceId
import app.reseam.patches.instagram.core.signatureCheck

private const val ACTION_BAR = "com.instagram.igds.components.actionbar.IgdsActionBar"

val inboxTitle = patch {
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)

    execute {
        val actionBarId = resourceId("id", "direct_inbox_action_bar")
        val actionBar = method("inboxCreated") { name("onCreateView"); literals(actionBarId) }.point { checkCast(ACTION_BAR) }

        actionBar.captureAs("actionBar").after { InboxTitle.attach(capture("actionBar")) }
        // Some accounts still get an older bar.
        actionBar.previous { invokeStatic { params(USER_SESSION); returns(Type.Boolean) } }.callee("hasActionBar")
            .before { whenTrue(InboxTitle.isUsed()) { returnTrue() } }
    }
}
