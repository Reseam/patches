// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.CodeScope
import app.reseam.patch.MethodTarget
import app.reseam.patch.MethodsTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.ValueRef
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.points

// The Compose model every post on every screen becomes before it is drawn.
val availablePost = klass("availablePost") { strings("AvailablePost(entryId=") }

/** A post as X stores it. */
val canonicalPost = klass("canonicalPost") { strings("CanonicalPost(id=") }

/** A post as timelines show it. It passes on the getters of its [canonicalPost], or of the post that one reposts. */
val contextualPost = klass("contextualPost") { strings("ContextualPost(canonicalPost=") }

val postOptionsState = klass("postOptionsState") { strings("PostOptionsState(showOptionsDialog=") }

/** What a post's buttons and options do: reply, like, report and the rest. */
val actionType = klass("actionType") { enumConstants("ViewCount", "UndoRetweet") }

val mediaPhoto = klass("mediaPhoto") { strings("MediaContentImage(mediaId=") }

val mediaVideo = klass("mediaVideo") { strings("MediaContentVideo(mediaId=") }

/** The composables that draw a post's header, and the options button each one ends with. */
data class PostHeader(val optionsButton: MethodTarget, val headers: MethodsTarget)

fun PatchRuntime.postHeader(): PostHeader {
    val optionsLabel = stringId("button_action_options_tweet")
    val optionsButton = method("postOptionsButton") {
        literals(optionsLabel)
        param(0, postOptionsState.descriptor)
    }
    val headers = methods("postHeaders") {
        param(0, availablePost.descriptor)
        calls(optionsButton)
    }
    return PostHeader(optionsButton, headers)
}

/**
 * Adds what [draw] composes to every post's header, just before the options button, so it lays out like X's own
 * header items. [draw] gets the post and the Composer, and must draw for every post: that keeps the
 * composition's shape fixed.
 */
fun PatchRuntime.addToPostHeaders(draw: CodeScope.(post: ValueRef, composer: ValueRef) -> Unit) {
    val (optionsButton, postHeaders) = postHeader()
    postHeaders.all.forEach { header ->
        val composer = header.composerAtEntry()
        header.points { calls(optionsButton) }.forEach {
            before { draw(paramOfType(availablePost.descriptor), local(composer)) }
        }
    }
}
