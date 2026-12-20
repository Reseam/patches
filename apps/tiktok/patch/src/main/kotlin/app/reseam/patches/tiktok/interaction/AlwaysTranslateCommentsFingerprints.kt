// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.klass
import app.reseam.patch.method

internal const val COMMENT = "com.ss.android.ugc.aweme.comment.model.Comment"

private val translationStateMachine =
    method("translationStateMachineTag") {
        name("getTag")
        stringsContaining("CommentTranslationStateMachine")
    }

// One of the coroutines through which a comment's translation state machine follows its state.
private val translationSubscription =
    method("translationSubscription") {
        stringsContaining("CommentTranslationStateMachine", ".subscribe$1")
    }

// Starts a bound comment's translation state machine. Until it runs, the machine ignores its
// Translate action, which the Translate button and the long-press Translate action call.
internal val translationStarted =
    method("translationStarted") {
        inClass(klass(translationStateMachine.owner))
        calls {
            owner(translationSubscription.owner)
            name("<init>")
        }
    }
