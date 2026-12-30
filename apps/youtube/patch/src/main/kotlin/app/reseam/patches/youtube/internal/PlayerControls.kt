// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.youtube.controls.bindings.PlayerControls

// Inflates youtube_video_exploder_controls_bottom_ui_container in place of youtube_controls_bottom_ui_container.
private const val BOLD_BOTTOM_CONTROLS = 45643739L
private const val BUTTON_STROKE = 45713296L
private val BOLD_BUTTONS = listOf(BOLD_BOTTOM_CONTROLS, 45709810L, BUTTON_STROKE)
// 45686474 (before 21.36) puts a circle behind the fullscreen button, and 45724241 sizes it.
private val BUTTON_CIRCLE = listOf(45686474L, 45724241L)

// Releases before the button stroke experiment only have the thin player buttons.
internal fun boldPlayerButtons() = hasFeature(BUTTON_STROKE)

private val visibilityEntityMethod = method("player controls visibility entity") {
    name("getPlayerControlsVisibility")
    flags(AccessFlags.PUBLIC)
    params()
    custom { returnType.startsWith("L") }
    opcodeSequence(Opcode.IGET, Opcode.INVOKE_STATIC)
}

private val visibilityEntityClass = classTarget("player controls visibility entity class") {
    bytecode.findClass(visibilityEntityMethod.owner) ?: error("player controls visibility class is missing")
}

private val visibilityEntityConstructor = method("player controls visibility constructor") {
    inClass(visibilityEntityClass)
    flags(AccessFlags.CONSTRUCTOR)
    returns(Type.Void)
    paramCount(1)
    custom { parameterTypes.singleOrNull()?.startsWith("L") == true }
}

private val visibilityStateField = visibilityEntityMethod
    .point("player controls visibility state field") { opcode(Opcode.IGET) }
    .field()

private val visibilityFactory = visibilityEntityMethod
    .point("player controls visibility factory") { invokeStatic { } }
    .callee()

val playerControls = patch {
    compatibleWith(YOUTUBE)

    execute {
        // Resource-seeded targets are intentionally created where they are used so the ids come
        // from this YouTube APK rather than from a copied resource table.
        val heatseeker = resources.id("heatseeker_viewstub")
        val fullscreen = resources.id("fullscreen_button")
        val bottomControlsInflate = bottomControlsInflate(resources.id(BOTTOM_CONTROLS_STUB))
        val overlayInflate = method("player controls overlay inflate") {
            flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
            hasParam(Type.View)
            returns(Type.Void)
            literals(heatseeker, fullscreen)
            opcode(Opcode.CHECK_CAST)
        }
        val controlsOwnerMethod = bottomControlsInflate
            .point("player controls owner method") { invokeVirtual { params(); returns(Type.Void) } }
            .callee()
        val controlsOverlay = method("player controls overlay visibility") {
            inClass(classTarget("player controls owner") {
                bytecode.findClass(controlsOwnerMethod.owner) ?: error("player controls owner is missing")
            })
            flags(AccessFlags.PRIVATE or AccessFlags.FINAL)
            params(Type.Boolean, Type.Boolean)
            returns(Type.Void)
        }
        overlayInflate
            .point("fullscreen button id") { literal(fullscreen) }
            .next { checkCast("android.widget.ImageView") }
            .captureAs("fullscreenButton", Type.View)
            .after { PlayerControls.setFullscreenCloseButton(capture("fullscreenButton")) }

        controlsOverlay.before { PlayerControls.setVisibility(param(0), param(1)) }
        visibilityEntityConstructor
            .point("resolved player controls visibility") { opcode(Opcode.IPUT_OBJECT) }
            .captureAs("visibilityContainer", visibilityEntityConstructor.parameterTypes.single())
            .after {
                PlayerControls.setPlayerControlsVisibility(call(visibilityFactory, capture("visibilityContainer").field(visibilityStateField)))
            }

        // YouTube enables the bold player buttons for every client, from a config a GmsCore install lacks until its
        // third launch.
        if (boldPlayerButtons()) {
            BOLD_BUTTONS.forEach { overrideOptionalBooleanFeature(it, PlayerControls.useBoldButtons) }
            BUTTON_CIRCLE.forEach(::enableBooleanFeature)
        } else disableBooleanFeature(BOLD_BOTTOM_CONTROLS)
    }
    afterDependents { addPlayerControlButtons() }
}
