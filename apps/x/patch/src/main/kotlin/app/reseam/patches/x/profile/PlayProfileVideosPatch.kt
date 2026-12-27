// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.canonicalPost
import app.reseam.patches.x.core.contextualPost
import app.reseam.patches.x.core.fieldsByLabel
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.core.mediaVideo
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.timeline.loadedTimeline
import app.reseam.patches.x.timeline.timeline
import app.reseam.patches.x.timeline.timelineInit
import app.reseam.patches.x.timeline.timelineItems
import app.reseam.patches.x.timeline.timelineKind
import app.reseam.patches.x.timeline.timelinePost
import app.reseam.patches.x.timeline.timelineState
import app.reseam.x.profile.bindings.ProfileVideos
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings

val playProfileVideos = patch(XPatchStrings.playProfileVideos) {
    description(XPatchStrings.playProfileVideosDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Profile, XStrings.sectionProfile, ProfileSettings.playProfileVideos))

    execute {
        ProfileVideos.entries.implement {
            val state = param(0).cast(timeline.descriptor).timelineState()
            whenInstanceOf(state, loadedTimeline.descriptor) { returnValue(state.cast(loadedTimeline.descriptor).field(timelineItems)) }
            returnNull()
        }
        ProfileVideos.posts.implement { returnValue(call(postsOfEntry, param(0).cast(timelineEntry.descriptor))) }
        ProfileVideos.videoId.implement {
            val entry = param(0).cast(timelinePost.descriptor)
            whenNotNull(entry.field(promotedMetadata)) { returnNull() }
            val result = entry.field(postResult)
            whenInstanceOf(result, contextualPost.descriptor) {
                val post = result.cast(contextualPost.descriptor)
                whenInstanceOf(ProfileVideos.singleMedia(post.call(postMedia)), mediaVideo.descriptor) { returnValue(post.call(postId)) }
            }
            returnNull()
        }

        timelineInit.after { ProfileVideos.track(thisObject, thisObject.fieldOfType(timelineKind.owner)) }
        // X's server leaves out videos it thinks were seen, and the player asks it for more unless it has a playlist.
        gate(ProfileSettings.playProfileVideos) {
            playerOpeners.all.also { check(it.isNotEmpty()) { "No post opens the video player" } }.forEach { opener ->
                opener.before { ProfileVideos.opensFrom(thisObject.fieldOfType(timelineKind.owner)) }
            }
            videoPlayerArgsInit.after {
                whenTrue(thisObject.field(fromProfile)) {
                    val pinned = thisObject.field(pinnedPost)
                    whenNotNull(pinned) {
                        val id = pinned.callInterface(pinnedPostId.owner, pinnedPostId.name, pinnedPostId.proto)
                        val videos = ProfileVideos.videosAround(id)
                        whenNotNull(videos) {
                            thisObject.set(boundedPlaylist, newInstance(playlistInit.owner, playlistInit.proto, id, videos))
                        }
                    }
                }
            }
        }
    }
}

private val videoPlayerArgs = klass("videoPlayerArgs") { strings("VideoTabArgs(pinnedPost=") }

// The constructor with a defaults mask calls this one.
private val videoPlayerArgsInit = videoPlayerArgs.method("<init>") { custom { Type.Int !in parameterTypes } }

private val pinnedPost = videoPlayerArgs.labelledField("pinnedPost")
private val fromProfile = videoPlayerArgs.labelledField("fromProfile")
private val boundedPlaylist = videoPlayerArgs.labelledField("boundedPlaylist")

private val playlistInit = klass("boundedPlaylist") { strings("BoundedPlaylist(postIds=") }
    .method("<init>") { custom { Type.Int !in parameterTypes } }

private val pinnedPostId = methodTarget("pinnedPostId") {
    klass(pinnedPost.type).classDef.virtualMethods.single { it.returnType == postId.returnType }
}

private val playerOpeners = methods("playerOpeners") {
    calls { owner(videoPlayerArgs.descriptor); name("<init>") }
    custom { classDef.instanceFields.map { it.fieldType }.containsAll(listOf(timelinePost.descriptor, timelineKind.owner)) }
}

private val timelineModule = klass("timelineModule") { strings("UrtTimelineModule(innerContent=") }

// What a post and a module, such as a thread, have in common.
private val timelineEntry = classTarget("timelineEntry") {
    bytecode.findClass(timelinePost.classDef.interfaces.single { it in timelineModule.classDef.interfaces })!!
}

private val postsOfEntry = method("postsOfEntry") {
    params(timelineEntry.descriptor)
    returns(Type.List)
    accesses { owner(timelineModule.descriptor) }
}

private val postResult = timelinePost.labelledField("postResult")
private val promotedMetadata = timelinePost.labelledField("promotedMetadata")

private val postId = contextualPost.method("getId")

private val postMedia = methodTarget("postMedia") {
    val media = fieldsByLabel(canonicalPost.method("toString")).getValue("media")
    val getter = canonicalPost.classDef.virtualMethods.single { method ->
        method.returnType == media.fieldType && method.instructions.any { it.fieldRef == media }
    }
    contextualPost.classDef.method(getter.name, getter.proto)!!
}
