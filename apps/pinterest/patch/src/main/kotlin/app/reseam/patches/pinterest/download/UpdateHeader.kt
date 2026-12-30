// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.pinterest.download

import app.reseam.patch.CodeScope
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.enumConstant
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.pinterest.inbox.bindings.UpdateHeader

private const val HEADER = "com.pinterest.gestalt.headerBar.GestaltHeaderBar"
private const val FUNCTION1 = "kotlin.jvm.functions.Function1"
private const val FUNCTION2 = "kotlin.jvm.functions.Function2"
private const val COLLECTIONS = "java.util.Collections"

// The header state's copy takes a bit for every value it keeps, and gets a new end action.
private const val KEEP_ALL_BUT_END_ACTIONS = 0b1111110111

private const val NO_ID = -1

/** An inbox update opens a page of pins that looks like a board but has no board menu, so its header gets the download. */
internal fun PatchRuntime.addUpdateDownload() {
    val title = resources.id("string", "download")?.toInt() ?: error("string/download missing")

    UpdateHeader.pins.implement { returnValue(param(0).cast(updateScreen.descriptor).call(updatePins)) }
    UpdateHeader.endIcons.implement {
        val actions = param(0).cast(headerState.descriptor).field(endActions)
        whenInstanceOf(actions, iconButtons.descriptor) { returnValue(actions.cast(iconButtons.descriptor).fieldOfType(Type.List)) }
        whenInstanceOf(actions, iconButton.descriptor) {
            val icon = actions.cast(iconButton.descriptor).fieldOfType(headerIcon.descriptor)
            returnValue(callStatic(COLLECTIONS, "singletonList", "(Ljava/lang/Object;)Ljava/util/List;", icon))
        }
        returnValue(callStatic(COLLECTIONS, "emptyList", "()Ljava/util/List;"))
    }
    UpdateHeader.withEndIcons.implement {
        whenEqual(param(1).size(), int(1)) {
            val icon = param(1).callInterface(Type.List, "get", "(I)Ljava/lang/Object;", int(0)).cast(headerIcon.descriptor)
            returnValue(withEndActions(param(0), newInstance(iconButton.descriptor, "(${headerIcon.descriptor})V", icon)))
        }
        returnValue(withEndActions(param(0), newInstance(iconButtons.descriptor, "(Ljava/util/List;)V", param(1))))
    }

    // The screen sets the state again when its share icon comes or goes, which drops the download.
    stateChanges.all.ifEmpty { error("The update screen sets no header state") }.forEach { change ->
        change.captureArgumentAs("header", 0).after {
            call(setHeaderState, capture("header"), UpdateHeader.addDownload(downloadIcon(title)))
        }
    }
    clicksSet.after {
        param(0).set(headerClicks, UpdateHeader.headerClicks(thisObject, param(0).field(headerClicks)))
    }
}

private fun CodeScope.downloadIcon(title: Int): ValueRef {
    val (icon, _, _, visibility) = headerIconInit.parameterTypes
    return newInstance(
        headerIcon.descriptor, headerIconInit.proto,
        staticField(klass(icon).enumConstant("DOWNLOAD")), newInstance(resourceText.descriptor, "(I)V", int(title)), nullObject,
        staticField(klass(visibility).enumConstant("VISIBLE")), bool(true), int(NO_ID),
    )
}

private fun CodeScope.withEndActions(state: ValueRef, actions: ValueRef) =
    call(
        copyHeaderState,
        state.cast(headerState.descriptor), nullObject, nullObject, nullObject, actions, nullObject, nullObject, nullObject, bool(false),
        int(KEEP_ALL_BUT_END_ACTIONS),
    )

private val updateScreen = klass("updateScreen") { strings("multiSectionNewsHubPresenterFactory") }

private val updatePins = method("updatePins") {
    inClass(updateScreen)
    params()
    returns(Type.ArrayList)
}

private val setUpHeader = method("setUpHeader") {
    inClass(updateScreen)
    params(HEADER)
    returns(Type.Void)
}
private val setHeaderState = setUpHeader.point { invokeStatic { params(HEADER, FUNCTION1) } }.callee("setHeaderState")
private val stateChanges = methods("updateHeaderStates") { inClass(updateScreen); calls(setHeaderState) }
    .points("updateHeaderState") { calls(setHeaderState) }
private val clicksSet = setUpHeader.point("headerClicksSet") { field { owner(HEADER); type(FUNCTION2) } }
private val headerClicks = clicksSet.field("headerClicks")

private val headerState = klass("headerState") { strings("TitleAndActions(title=", ", endActions=") }
private val endActions = headerState.method("toString").point { string(", endActions=") }
    .next { opcode(Opcode.IGET_OBJECT) }.field("endActions")
private val copyHeaderState = method("copyHeaderState") {
    inClass(headerState)
    param(0, headerState.descriptor)
    returns(headerState.descriptor)
}

private val headerIcon = klass("headerIcon") { strings("HeaderBarIcon(icon=") }
// Search headers have a single icon button of their own, with another icon type.
private val iconButton = klass("headerIconButton") { strings("SingleIconButton(icon="); hasInstanceField(headerIcon.descriptor) }
private val iconButtons = klass("headerIconButtons") { strings("IconButtons(icons=") }
private val headerIconInit = method("headerIconInit") {
    inClass(headerIcon)
    name("<init>")
    paramCount(6)
}

private val resourceText = klass("resourceText") { strings("StringResource(resId=") }
