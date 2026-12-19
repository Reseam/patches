// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.regA
import app.reseam.patch.dex.typeRef
import app.reseam.patch.dex.writers
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.COMPOSER
import app.reseam.patches.x.core.FUNCTION0
import app.reseam.patches.x.core.FUNCTION1
import app.reseam.patches.x.core.MODIFIER
import app.reseam.patches.x.core.PADDING_MASK_ALL_BUT_END
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.captureArguments
import app.reseam.patches.x.core.capturedArguments
import app.reseam.patches.x.core.drawableId
import app.reseam.patches.x.core.modifierCompanion
import app.reseam.patches.x.core.singleton
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.unitInstance
import app.reseam.patches.x.core.with
import app.reseam.patches.x.core.xIcon
import app.reseam.patches.x.core.xSettings
import app.reseam.x.compose.bindings.NotInterestedClick
import app.reseam.x.settings.VideoSettings
import app.reseam.x.settings.XStrings

val notInterestedButton = patch(XPatchStrings.notInterestedButton) {
    description(XPatchStrings.notInterestedButtonDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionVideo, VideoSettings.notInterestedButton))

    execute {
        val label = stringId("immersive_video_not_interested_in_this_option").toInt()
        val icon = drawableId("ic_vector_frown_circle")
        NotInterestedClick.invoke.implement {
            thisObject.fieldOfType(Type.Object).cast(FUNCTION1)
                .callInterface(FUNCTION1, "invoke", "(${Type.Object})${Type.Object}", staticField(notInterested))
            returnValue(staticField(unitInstance))
        }

        gate(VideoSettings.notInterestedButton) {
            val optionsButton = playerTopBar.point { invokeStatic { hasParam(xIcon.descriptor); hasParam(Type.String); hasParam(COMPOSER) } }
            val drawButton = optionsButton.callee("drawPlayerButton")
            val stringResource = optionsButton.previous { invokeStatic { params(COMPOSER, Type.Int); returns(Type.String) } }.callee("stringResource")
            val padding = playerTopBar.point {
                invokeStatic { params(MODIFIER, Type.Float, Type.Float, Type.Float, Type.Float, Type.Int); returns(MODIFIER) }
            }.callee("padding")
            optionsButton.captureArguments(drawButton).before {
                val composer = capture("argument${drawButton.parameterTypes.indexOf(COMPOSER)}")
                val spaced = call(padding, staticField(modifierCompanion), float(0f), float(0f), float(GAP_DP), float(0f), int(PADDING_MASK_ALL_BUT_END))
                val arguments = capturedArguments(drawButton)
                    .with(drawButton, Type.String, call(stringResource, composer, int(label)))
                    .with(drawButton, xIcon.descriptor, newInstance(xIcon.descriptor, "(IZ)V", int(icon), bool(false)))
                    .with(drawButton, MODIFIER, spaced)
                    .toMutableList()
                // The first Function0 shows the player's controls again; the second is the click.
                arguments[drawButton.parameterTypes.lastIndexOf(FUNCTION0)] =
                    newInstance(NotInterestedClick.descriptor, "(${Type.Object})V", thisObject.field(playerEvents))
                call(drawButton, *arguments.toTypedArray())
            }
        }
    }
}

private const val GAP_DP = 8f

// The top bar of the portrait player: Download, Clip and the options button.
private val playerTopBar = method("playerTopBar") {
    strings("top_bar_download", "top_bar_clip", "top_bar_end")
}

// R8 merged the top bar into a lambda class that keeps its captures as Objects. The player's event callback is the
// one it casts to Function1.
private val playerEvents = fieldTarget("playerEvents") {
    val method = playerTopBar.method
    method.instructions.withIndex().firstNotNullOf { (index, instruction) ->
        instruction.takeIf { it.opcode == Opcode.CHECK_CAST && it.typeRef == FUNCTION1 }
            ?.let { method.writers(index, it.regA!!)?.indices?.singleOrNull() }
            ?.let { method.instructions[it].fieldRef }
            ?.takeIf { it.definingClass == method.classDef.descriptor }
    }
}

private val notInterested = klass("notInterested") { strings("VideoNotInterestedClicked") }.singleton("notInterested")
