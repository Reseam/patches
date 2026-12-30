// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.interaction.bindings.CommentTranslation
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val alwaysTranslateComments =
    patch(TikTokPatchStrings.alwaysTranslateComments) {
        description(TikTokPatchStrings.alwaysTranslateCommentsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionComments,
                InterfaceSettings.alwaysTranslateComments,
            ),
        )

        execute {
            gate(InterfaceSettings.alwaysTranslateComments) {
                translationStarted.after {
                    whenTrue(CommentTranslation.shouldTranslate(thisObject.fieldOfType(COMMENT))) {
                        thisObject.callVirtual(translationStarted.owner, "translate", "()V")
                    }
                }
            }
        }
    }

private const val COMMENT = "com.ss.android.ugc.aweme.comment.model.Comment"
private const val STATE_MACHINE = "CommentTranslationStateMachine"

private val stateMachineTag =
    method("stateMachineTag") {
        name("getTag")
        stringsContaining(STATE_MACHINE)
    }

private val stateSubscription =
    method("stateSubscription") { stringsContaining(STATE_MACHINE, ".subscribe$1") }

// The state machine ignores its translate action until this has run.
private val translationStarted =
    method("translationStarted") {
        inClass(klass(stateMachineTag.owner))
        calls {
            owner(stateSubscription.owner)
            name("<init>")
        }
    }
