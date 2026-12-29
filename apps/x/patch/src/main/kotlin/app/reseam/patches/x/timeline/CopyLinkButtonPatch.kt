// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.CodeScope
import app.reseam.patch.FieldTarget
import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.COMPOSER
import app.reseam.patches.x.core.FUNCTION2
import app.reseam.patches.x.core.MODIFIER
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.actionType
import app.reseam.patches.x.core.contextualPost
import app.reseam.patches.x.core.drawableId
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.core.newIcon
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.unitInstance
import app.reseam.patches.x.core.xIcon
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.x.actionbar.bindings.ActionBar
import app.reseam.x.compose.bindings.CopyLinkIcon
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings
import app.reseam.x.share.bindings.CopyLink

val copyLinkButton = patch(XPatchStrings.copyLinkButton) {
    description(XPatchStrings.copyLinkButtonDescription)
    compatibleWith(X)
    dependsOn(actionBar, featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.copyLinkButton))

    execute {
        gate(TimelineSettings.copyLinkButton) {
            completeEntries.before {
                val button = newInstance(
                    actionBarEntry.descriptor, "(${actionType.descriptor}${BOXED_LONG}${Type.Boolean})V", copyLink(), nullObject, bool(true),
                )
                ActionBar.addBeforeShare(capture("entries"), button)
            }
        }
        fitButtonsClosely(TimelineSettings.copyLinkButton)

        // X's action bar has no such button, so it is drawn and laid out as Share is, with its own icon.
        for (table in listOf(drawnActions, placedActions)) treatAsShare(table)
        val action = actionButton.reserveLocal("action", actionType.descriptor)
        actionButton.before { local(action).assign(param(0)) }
        actionButton.points { invokeDirect { name("<init>"); owner(iconContent.owner) } }.forEach {
            captureArgumentAs("content", 0, FUNCTION2).captureArgumentAs("style", 1).captureArgumentAs("size", 2).after {
                whenEqual(local(action), copyLink()) {
                    val modifier = call(iconSize, capture("style").field(iconModifier), capture("size"))
                    capture("content").assign(newInstance(CopyLinkIcon.descriptor, "(${Type.Object})V", modifier))
                }
            }
        }
        val icon = drawableId("ic_vector_link")
        val label = stringId("copy_link").toInt()
        CopyLinkIcon.invoke.implement {
            val composer = param(0).cast(COMPOSER)
            call(
                drawIcon, newIcon(int(icon)), call(iconLabel, composer, int(label)), thisObject.fieldOfType(Type.Object).cast(MODIFIER),
                long(0), bool(false), composer, int(0), int(ICON_DEFAULTS_TINT_AND_MIRROR),
            )
            returnValue(staticField(unitInstance))
        }

        val copied = stringId("copied_to_clipboard").toInt()
        actionBarEvents.before {
            whenInstanceOf(lastParam, buttonClick.descriptor) {
                val entry = lastParam.cast(buttonClick.descriptor).field(clickedEntry)
                whenEqual(entry.field(entryAction), copyLink()) {
                    val link = param(0).fieldOfType(contextualPost.descriptor).callVirtual(contextualPost.descriptor, "getUrl", "()${Type.String}")
                    CopyLink.copy(param(0).fieldOfType(Type.Context), link, int(copied))
                    returnVoid()
                }
            }
        }
    }
}

private const val ICON_DEFAULTS_TINT_AND_MIRROR = 0b11000

private fun CodeScope.copyLink(): ValueRef = enumValue(actionType.descriptor, "CopyLinkToTweet")

/** Gives the copy link button Share's number in the [table] of a `when` on the action type. */
private fun treatAsShare(table: FieldTarget) {
    klass(table.owner).method("<clinit>").after {
        val numbers = staticField(table)
        numbers[ordinal(copyLink())] = numbers[ordinal(enumValue(actionType.descriptor, "Share"))]
    }
}

private fun CodeScope.ordinal(action: ValueRef): ValueRef = action.callVirtual("java.lang.Enum", "ordinal", "()I")

private val drawnActions = actionButton.actionNumbers("drawnActions")

private val placedActions = drawActionBar.actionNumbers("placedActions")

private fun MethodTarget.actionNumbers(name: String): FieldTarget = point { field { type("[I") } }.field(name)

private val iconContent = actionButton
    .point { invokeDirect { name("<init>"); paramCount(3); hasParam(Type.Float); hasParam("B") } }
    .callee("iconContent")

private val drawIconContent = method("drawIconContent") {
    inClass(klass(iconContent.owner))
    name("invoke")
}

private val drawIcon = drawIconContent.point { invokeStatic { hasParam(xIcon.descriptor); hasParam(COMPOSER) } }.callee("drawActionIcon")

private val iconLabel = drawIconContent.point { invokeStatic { params(COMPOSER, Type.Int); returns(Type.String) } }.callee("iconLabel")

private val iconSize = drawIconContent.point { invokeStatic { params(MODIFIER, Type.Float); returns(MODIFIER) } }.callee("iconSize")

private val iconModifier = drawIconContent.point { field { owner(iconContent.parameterTypes.first()); type(MODIFIER) } }.field("iconModifier")

private val buttonClick = klass("buttonClick") { strings("DidClickInlineActionEntry(inlineActionEntry=") }

private val clickedEntry = buttonClick.labelledField("inlineActionEntry")

private val actionBarEvents = method("actionBarEvents") {
    inClass(klass(actionBarEntries.owner))
    strings("undo_retweet_sheet")
}
