// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.feed

import app.reseam.instagram.feed.bindings.LiveVideos
import app.reseam.instagram.settings.FeedSettings
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.mediaModel
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.internal.feedItemBuilder
import app.reseam.patches.instagram.refs.reelRefs
import app.reseam.patches.instagram.refs.reelsShown

val hideLiveVideos = patch(InstagramPatchStrings.hideLiveVideos) {
    description(InstagramPatchStrings.hideLiveVideosDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck, reelRefs)
    settings(instagramSettings, section(InstagramSettingsPages.Feed, FeedSettings.hideLiveVideos))

    execute {
        LiveVideos.homePost.implement { returnValue(param(0).cast(homeItem.descriptor).call(homeItemPost)) }
        gate(FeedSettings.hideLiveVideos) {
            homeFilter.before { whenTrue(LiveVideos.isLive(param(0))) { returnFalse() } }
            reelsShown.forEach { it.before { param(0).assign(LiveVideos.withoutLives(param(0))) } }
        }
    }
}

private val homeItem = classTarget("homeItem") {
    val filled = klass(feedItemBuilder.owner).classDef.methods.single { it.parameterTypes.size == 2 && it.returnType == Type.Void }
    klass(filled.parameterTypes[1]).classDef
}

private val homeItemPost = method("homeItemPost") { inClass(homeItem); params(); returns(mediaModel.descriptor) }

private val itemChecks = methods("itemChecks") {
    calls { owner(homeItem.descriptor); returns(mediaModel.descriptor) }
    params(Type.Object)
    returns(Type.Boolean)
}

private val homeFilter = methodTarget("homeFilter") { itemChecks.all.single { filtersList(it.owner) }.method }

// A list filter answers for each item and is told when the list is done.
private fun PatchRuntime.filtersList(owner: String) = klass(owner).classDef.interfaces.mapNotNull(bytecode::findClass).any { filter ->
    filter.methods.map { it.parameterTypes to it.returnType }.toSet() == setOf(listOf(Type.Object) to Type.Boolean, emptyList<String>() to Type.Void)
}
