// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.core

import app.reseam.patch.CodeScope
import app.reseam.patch.MethodTarget
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

// The notes and Active now row above the chats. With nobody online it answers its children builder's empty result,
// which is how any Litho section with nothing to show answers.
val activeNow = method("activeNow") {
    strings("inbox_thread_list_live_query__data_%s_load_glimmer_for_active_now")
    paramCount(1)
}

private val emptyChildrenInit = activeNow.point { invokeDirect { name("<init>"); params() } }.callee("emptyChildrenInit")

/** Returns the empty children of a section from [section], a section's children builder. */
fun CodeScope.returnEmptySection(section: MethodTarget) {
    returnValue(newInstance(emptyChildrenInit.owner).field(klass(emptyChildrenInit.owner).fieldOfType(section.returnType)))
}
