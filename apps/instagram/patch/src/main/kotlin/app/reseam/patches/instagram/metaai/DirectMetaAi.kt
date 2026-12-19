// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.metaai

import app.reseam.instagram.settings.MetaAiSettings
import app.reseam.patch.PatchRuntime
import app.reseam.patch.PointTarget
import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.literal
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patches.instagram.core.USER_SESSION

private const val SEARCH_CONTROLLER = "com.instagram.ui.widget.search.SearchController"
private const val META_AI_ARGUMENT = 12
private const val PLATFORM_SEARCH_HINT = 0x0104000c // android.R.string.search_go
private const val VIEW_GONE = 8

internal fun PatchRuntime.hideMetaAiInDirect() {
    val shareButtonId = resources.id("id", "meta_ai_share_button")?.toLong() ?: error("id/meta_ai_share_button missing")
    val controllerCreated = method("searchControllerCreated") {
        inClass(klass(SEARCH_CONTROLLER))
        literals(shareButtonId)
    }
    val shareButton = controllerCreated.point { literal(shareButtonId) }.next { opcode(Opcode.IPUT_OBJECT) }.field("metaAiShareButton")
    val hints = listOf(firstHint, secondHint).map { it.instruction.literal!! }
    val hintLoads = methods("metaAiHintLoads") { literals(*hints.toLongArray()) }.points { where { literal in hints } }.all
    val flagReads = listOf(suggestionsFlag, promptsFlag).flatMap(::readsOf)

    gate(MetaAiSettings.hideInDirect) {
        masterGate.alwaysReturn(false)
        searchSetup.before { capture("metaAiEnabled").assign(bool(false)) }
        controllerCreated.after {
            thisObject.field(viewHolder).field(shareButton).callVirtual("android.view.View", "setVisibility", "(I)V", int(VIEW_GONE))
        }
        // The search screen and the inbox bar both load the "Search or ask Meta AI" hints.
        hintLoads.forEach { load ->
            load.captureAs("hint", Type.Int).after { capture("hint").assign(int(PLATFORM_SEARCH_HINT)) }
        }
        flagReads.forEach { read ->
            read.captureAs("enabled", Type.Boolean).after { capture("enabled").assign(bool(false)) }
        }
    }
}

private val viewHolder = klass(SEARCH_CONTROLLER).field("viewHolder")

private val metaAiGates = klass("metaAiGates") { strings("Ask Meta AI about this", "Summarize reel", "Find me similar reels") }

// The see-all DM search screen checks only the master gate; the other DM gates call it first.
private val masterGate = method("directMetaAiGate") {
    inClass(metaAiGates)
    params(USER_SESSION)
    returns(Type.Boolean)
    calledBy(klass("instagram.features.direct.inbox.fragment.DirectSearchInboxSeeAllFragment").method("onCreate"))
}

private val searchView = klass("instagram.features.direct.inbox.fragment.DirectSearchInboxFragment").method("onCreateView")

private val searchSetup = searchView
    .point { invokeDirect { owner(SEARCH_CONTROLLER); name("<init>") } }
    .captureArgumentAs("metaAiEnabled", META_AI_ARGUMENT, Type.Boolean)

private val secondHint = searchView.point {
    resultOf(Type.Boolean)
    then { opcode(Opcode.CONST) }
    then { opcode(Opcode.IF_EQZ) }
    then { opcode(Opcode.CONST) }
}

private val firstHint = secondHint.previous { opcode(Opcode.CONST) }

private val searchRows = method("directSearchRows") { strings("META_AI_TYPEAHEAD", "NULL_STATE_PROMPTS") }

private val suggestionsFlag = searchRows.point { string("META_AI_TYPEAHEAD") }.previous { opcode(Opcode.CONST_WIDE) }

private val promptsFlag = searchRows.point { string("NULL_STATE_PROMPTS") }.next { opcode(Opcode.CONST_WIDE) }

private fun readsOf(flag: PointTarget): List<PointTarget> {
    val id = flag.instruction.literal!!
    return methods("metaAiFlag$id") { literals(id) }
        .points { literal(id); then(within = 6) { resultOf(Type.Boolean) } }
        .all.also { check(it.isNotEmpty()) { "No reads of DM Meta AI flag $id" } }
}
