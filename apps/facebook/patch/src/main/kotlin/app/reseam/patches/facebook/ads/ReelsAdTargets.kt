// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.ads

import app.reseam.patch.MethodsTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.classTarget
import app.reseam.patch.descriptor
import app.reseam.patch.dex.DexClass
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patches.facebook.core.FB_USER_SESSION
import app.reseam.patches.facebook.core.GRAPHQL_STORY

// Null is the pools' answer when no ad is free; the Reels loader then goes on with organic items.
internal val reelsAdPoolVends = methods("reelsAdPoolVends") { strings("watch_ad_position_selection", "existing_stories_count") }

internal val shortsAdPool = klass("shortsAdPool") { strings("ad_insertion_no_eligible_slot") }

private fun MethodsTarget.vend(withSession: Boolean) = all.single { (descriptor(FB_USER_SESSION) in it.parameterTypes) == withSession }

internal val shortsAdPoolVend = method("shortsAdPoolVend") {
    inClass(shortsAdPool)
    name(reelsAdPoolVends.vend(withSession = false).name)
    params(*reelsAdPoolVends.vend(withSession = false).parameterTypes.toTypedArray())
}

private val adPoolBase = classTarget("adPoolBase") {
    bytecode.findClass(bytecode.findClass(shortsAdPool.descriptor)!!.superclass!!)!!
}

// The Feed Reels row pool inherits this vend from the base every ad pool shares.
internal val inheritedAdPoolVend = method("inheritedAdPoolVend") {
    inClass(adPoolBase)
    name(reelsAdPoolVends.vend(withSession = true).name)
    params(*reelsAdPoolVends.vend(withSession = true).parameterTypes.toTypedArray())
}

internal val reelsAdInsert = method("reelsAdInsert") {
    inClass(klass("reelsController") { strings("VideoHomeDataControllerImpl.init()") })
    paramCount(2)
    hasParam(Type.Int)
    returns(Type.Void)
}

internal val shortsRealtimeAdInsert = method("shortsRealtimeAdInsert") {
    strings("insertion_failure_criteria_not_match")
    hasParam(Type.Boolean)
}

internal val sfdAdInsert = method("sfdAdInsert") { strings("Failed to insert SFD ad") }

internal val profileReelsAdQuery = method("profileReelsAdQuery") { strings("MAIN_PROFILE_TAB_VDD") }

internal val reelsVideoAdQuery = method("reelsVideoAdQuery") {
    strings("requested_ad_format", "scroll_fetch_metric")
    returns(Type.Void)
}

internal val videoAdBreakFetches = methods("videoAdBreakFetches") {
    strings("ad_query_send_reason")
    hasParam(Type.Boolean)
}

internal val extendedAdBreakFetch = method("extendedAdBreakFetch") {
    strings("Fetch adbreak when already fetching")
    paramCount(4)
}

private const val COLLECTION = "java.util.Collection"

// The SFD ad task is handed the Reels item collection and the ad item it puts in.
private fun PatchRuntime.sfdAdTaskTypes(): List<DexClass> =
    bytecode.findClass(sfdAdInsert.owner)!!.methods.single { it.name == "<init>" }.parameterTypes.mapNotNull(bytecode::findClass)

internal val reelItemCollection = classTarget("reelItemCollection") {
    sfdAdTaskTypes().single { type -> type.methods.any { it.parameterTypes == listOf(Type.Int, descriptor(COLLECTION)) } }
}

// The one item type the task gets that answers a story: every Reels ad extends it.
internal val reelAdItem = classTarget("reelAdItem") {
    sfdAdTaskTypes().single { type -> type.methods.any { it.parameterTypes.isEmpty() && it.returnType == descriptor(GRAPHQL_STORY) } }
}

// The server puts its ads in the fetched pages, which go into the collection's list here: at a position and at the end.
internal val reelPageInserts = methods("reelPageInserts") {
    inClass(klass(reelItemCollection.descriptor))
    hasParam(COLLECTION)
    returns(Type.Boolean)
    calls { owner(Type.List); name("addAll") }
}

// The loader's single reels and edge swaps go into the list here.
internal val reelItemPlace = method("reelItemPlace") {
    inClass(klass(reelItemCollection.descriptor))
    returns(Type.Void)
    calls { owner(Type.List); name("add"); params(Type.Int, Type.Object) }
}

// Tells the collection's listeners about each new item, with the page as the caller got it.
internal val reelPageAnnounce = method("reelPageAnnounce") {
    inClass(klass(reelItemCollection.descriptor))
    returns(Type.Void)
    hasParam(COLLECTION)
    paramCount(2)
}

// The controller reads each fetched section's own item list, and the screen keeps reading that list.
internal val reelSectionItemsRead = method("reelSections") {
    inClass(klass(reelsAdInsert.owner))
    params(Type.List)
    returns(Type.Boolean)
}.point { opcode(Opcode.CHECK_CAST) }
    .captureAs("section")
    .next { field { type(Type.List) } }
    .captureAs("items")

internal val reelSectionItems = reelSectionItemsRead.field("reelSectionItems")

