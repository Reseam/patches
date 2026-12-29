// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.canonicalPost
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.patches.x.featureswitches.forceFeatureSwitches
import app.reseam.x.actionbar.bindings.ActionBar

val actionBar = patch {
    compatibleWith(X)

    execute {
        ActionBar.entryAction.implement { returnValue(param(0).cast(actionBarEntry.descriptor).field(entryAction)) }
        ActionBar.entryCount.implement { returnValue(param(0).cast(actionBarEntry.descriptor).field(entryCount)) }
    }
}

internal val actionBarEntry = klass("actionBarEntry") { strings("InlineActionEntry(actionType=") }

internal val entryAction = actionBarEntry.labelledField("actionType")

private val entryCount = actionBarEntry.labelledField("count")

internal val barEntries = actionBarState.labelledField("entries")

internal val isDownvoted = canonicalPost.labelledField("isDownvoted")

internal val actionBarEntries = method("actionBarEntries") {
    returns(actionBarState.descriptor)
    accesses { owner(isDownvoted.owner); name(isDownvoted.name) }
}

internal val completeEntries = actionBarEntries
    .point { invokeStatic { params("Ljava/lang/Iterable;"); returns(barEntries.type) } }
    .captureArgumentAs("entries", 0, Type.List)

internal val isOpenedPost = actionBarEntries
    .point { string("android_grok_replaces_view_count_enabled") }
    .previous { field { owner(actionBarEntries.owner); type(Type.Boolean) } }
    .field("isOpenedPost")

internal val drawActionBar = method("drawActionBar") {
    param(0, actionBarState.descriptor)
    calls(klass("actionBarSizing") { strings("InlineActionSizing(counterFontSize=") }.method("<init>"))
}

/** Lets X narrow the space between buttons while [setting] is on, before it drops one. Requires [featureSwitchOverrides]. */
internal fun PatchRuntime.fitButtonsClosely(setting: ToggleSetting) =
    forceFeatureSwitches(setting, "android_font_engagement_bar_compact_fit_enabled" to "true")
