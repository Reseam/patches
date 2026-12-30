// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patch.types.NewField
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.x.postmetrics.bindings.ExactCounts
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings

val exactViewCounts = patch(XPatchStrings.exactViewCounts) {
    description(XPatchStrings.exactViewCountsDescription)
    compatibleWith(X)
    dependsOn(actionBar, featureSwitchOverrides)
    settings(
        xSettings,
        section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.exactViewCounts, TimelineSettings.exactPostCounts),
    )

    execute {
        showExactCounts()
        shortenCountsToFit()
        actionButtonsOutsideBars().forEach { caller ->
            caller.point { calls(actionButton) }
                .captureArgumentAs("action", 0)
                .captureArgumentAs("count", actionButton.parameterTypes.indexOf(BOXED_LONG))
                .captureArgumentAs("text", countText)
                .before { capture("text").assign(ExactCounts.countText(capture("action"), capture("count"), capture("text"))) }
        }
        gate(TimelineSettings.exactViewCounts) {
            openedPostViews()
                .point { invokeStatic { params(Type.Long, "android.content.res.Resources"); returns(Type.String) } }
                .next { resultOf(Type.String) }
                .captureAs("count")
                .after { capture("count").assign(ExactCounts.exactCount(param(0))) }
        }
        for (setting in listOf(TimelineSettings.exactViewCounts, TimelineSettings.exactPostCounts)) fitButtonsClosely(setting)
    }
}

private fun showExactCounts() {
    drawActionBar.point { calls(formatCount) }
        .next { invokeVirtual { params(Type.Object); returns(Type.Void) } }
        .captureArgumentAs("texts", 1, Type.List)
        .before { capture("texts").assign(ExactCounts.countTexts(param(0).field(barEntries), capture("texts"))) }
}

/**
 * Shortens exact counts that push buttons out of an action bar. Only the layout knows how much room there is, and all
 * it gets of a bar is what each button says about itself, so the buttons carry their bar's counts to it.
 */
private fun PatchRuntime.shortenCountsToFit() {
    val state = mutableStateOf.returnType
    ExactCounts.newState.implement { returnValue(call(mutableStateOf, param(0))) }
    ExactCounts.stateValue.implement { returnValue(param(0).cast(state).callVirtual(state, "getValue", "()${Type.Object}")) }
    ExactCounts.setStateValue.implement {
        param(0).cast(state).callVirtual(state, "setValue", "(${Type.Object})V", param(1))
        returnVoid()
    }

    barButton.classDef.addField(NewField(COUNTS_FIELD, Type.Object, AccessFlags.PUBLIC.toUInt(), null))
    val counts = barButton.field(COUNTS_FIELD)
    barButtons.point { calls(barButton.method("<init>")) }.captureArgumentAs("button", 0).after {
        capture("button").set(counts, thisObject.fieldOfType(Type.List))
    }
    // Compose keeps the old button when the new one equals it.
    barButton.method("equals").after {
        whenTrue(result) {
            whenNotEqual(thisObject.field(counts), param(0).cast(barButton.descriptor).field(counts)) { returnFalse() }
        }
    }
    ExactCounts.buttonCounts.implement {
        returnValue(call(measuredButton, param(0).cast(measuredButton.parameterTypes.single())).field(counts))
    }
    // The last of these calls picks the buttons to show. The ones before it try X's two spacings.
    layoutBar.points { calls(fittingButtons) }.all.last()
        .captureArgumentAs("width", 0)
        .captureArgumentAs("gap", 3)
        .captureArgumentAs("widths", 4, Type.List)
        .next { resultOf(fittingButtons.returnType) }
        .captureAs("visible")
        .after { ExactCounts.fit(param(1), capture("visible"), capture("widths"), capture("gap"), capture("width")) }
}

private fun PatchRuntime.actionButtonsOutsideBars(): List<MethodTarget> =
    actionButtonCallers.all.filter { caller -> klass(caller.owner).classDef.instanceFields.none { it.fieldType == actionBarState.descriptor } }

private const val COUNTS_FIELD = "reseamCounts"

private val mutableStateOf = completeEntries.next { invokeStatic { params(Type.Object) } }.callee("mutableStateOf")

private val formatCount = drawActionBar
    .point { invokeStatic { params(Type.Long, "android.content.res.Resources"); returns(Type.String) } }
    .callee("formatCount")

private val barButton = klass("barButton") { strings("InlineActionData(isCounted=") }

private val barButtons = method("barButtons") {
    name("invoke")
    calls(barButton.method("<init>"))
}

private val measuredButton = method("measuredButton") {
    inClass(klass(drawActionBar.owner))
    returns(barButton.descriptor)
}

private val fittingButtons = method("fittingButtons") {
    inClass(klass(drawActionBar.owner))
    returns("java.util.LinkedHashSet")
}

private val layoutBar = method("layoutBar") { calls(fittingButtons) }
