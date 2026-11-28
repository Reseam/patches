// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.player

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.ref
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patch.types.FieldRef
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.playerui.bindings.DisableAutoCaptions
import app.reseam.youtube.settings.PlayerOverlaySettings
import app.reseam.youtube.settings.YouTubeStrings

val disableAutoCaptions = patch(YouTubePatchStrings.disableAutoCaptions) {
    description(YouTubePatchStrings.disableAutoCaptionsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings)
    settings(youTubeSettings, section(YouTubeSettingsPages.Overlay, YouTubeStrings.sectionPlayerOverlay, PlayerOverlaySettings.disableAutoCaptions))

    execute {
        val subtitleTrack = method("subtitle track option") {
            flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
            params()
            returns(Type.Boolean)
            strings("DISABLE_CAPTIONS_OPTION")
        }
        val track = subtitleTrack.method.owner

        val pcStart = method("start video informer") {
            strings("pc")
            paramCount(4)
            returns(Type.Void)
        }
        pcStart.before { DisableAutoCaptions.setUserChoseTrack(bool(false)) }

        // The press is caught before the button asks the player for a track. It posts a task carrying
        // the boolean, which newer builds merge with other tasks, so only that parameter is the same
        // in every version.
        val captionsButtonPress = method("captions button press") {
            inClass(klass(subtitleButtonController.method.owner))
            params(Type.Boolean)
            returns(Type.Void)
            calls { name("<init>"); hasParam(Type.Boolean) }
        }
        captionsButtonPress.before { DisableAutoCaptions.setUserChoseTrack(bool(true)) }

        // The player's choice without a reason is how the captions list, whether a native sheet or a
        // server-built one, hands over the track the user picked.
        val reasonlessChoice = method("player subtitle track choice") {
            params(track)
            returns(Type.Void)
            custom {
                instructions.size == 3 &&
                    instructions[0].opcode == Opcode.SGET_OBJECT &&
                    instructions[1].methodRef?.proto?.startsWith("($track") == true
            }
        }
        val reasonedChoice = reasonlessChoice.method.instructions.firstNotNullOf { it.methodRef }
        // Turning captions off there lets the setting keep them off again.
        reasonlessChoice.before {
            whenTrue(param(0).call(subtitleTrack)) {
                DisableAutoCaptions.setUserChoseTrack(bool(false))
            } otherwise {
                DisableAutoCaptions.setUserChoseTrack(bool(true))
            }
        }

        // Every track change reaches the subtitle controller as one event, whether the player chose
        // the track, the user did, or the controller itself picked the default when captions loaded.
        val player = requireNotNull(bytecode.findClass(reasonedChoice.definingClass)) { "The player class is missing" }
        val controller = player.method(reasonedChoice.name, reasonedChoice.proto)!!.instructions
            .firstNotNullOf { instruction -> instruction.methodRef?.takeIf { it.proto.startsWith("($track") } }
            .definingClass
        val trackOf: (String) -> FieldRef? = { type ->
            bytecode.findClass(type)?.instanceFields?.singleOrNull { it.fieldType == track }?.ref
        }
        val trackChange = method("subtitle track change") {
            inClass(klass(controller))
            paramCount(1)
            returns(Type.Void)
            custom { trackOf(parameterTypes[0]) != null }
        }
        val changedTrack = trackOf(trackChange.method.parameterTypes[0])!!
        trackChange.before {
            val changed = param(0).field(changedTrack)
            whenTrue(changed) {
                whenFalse(changed.call(subtitleTrack)) {
                    whenTrue(DisableAutoCaptions.disableAutoCaptions()) { returnVoid() }
                }
            }
        }
    }
}
