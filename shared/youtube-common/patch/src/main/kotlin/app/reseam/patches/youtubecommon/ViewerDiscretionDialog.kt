// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate
import app.reseam.youtube.playability.bindings.ViewerDiscretionDialog

private const val ALERT_DIALOG = "android.app.AlertDialog"
private const val ALERT_DIALOG_BUILDER = "android.app.AlertDialog\$Builder"

fun PatchRuntime.skipViewerDiscretionDialog(setting: ToggleSetting) {
    // Which dialog is on screen is not knowable from the dialog itself, so the extension keeps
    // the last playability status and only dismisses the dialogs that status can produce.
    gate(setting) {
        playabilityGuard.before {
            ViewerDiscretionDialog.setPlayabilityStatus(param(0))
        }

        dialogShown.after {
            ViewerDiscretionDialog.confirm(capture("dialog"))
        }
    }

    // Tracked points remain attached to their instructions as either hook is emitted.
    gate(setting) {
        modernDialogCreated.after {
            ViewerDiscretionDialog.confirm(capture("dialog"))
        }
        modernDialogChosen.after {
            capture("modern").assign(ViewerDiscretionDialog.useModernDialog(capture("modern")))
        }
    }
}

// The playability status the player response reports; the enum names its constants.
private val playabilityStatus = klass("playabilityStatus") {
    strings("GL_PLAYBACK_REQUIRED")
}

// The normal-response guard compares one status; the other predicate accepts several.
private val playabilityGuard = method("playabilityGuard") {
    flags(AccessFlags.STATIC)
    params(playabilityStatus.descriptor)
    returns(Type.Boolean)
    custom { instructions.count { it.fieldRef?.definingClass == playabilityStatus.descriptor } == 1 }
}

// The plain dialog: built, created, and shown in one method.
private val viewerDiscretionDialog = method("viewerDiscretionDialog") {
    returns(Type.Void)
    paramCount(3)
    hasParam(Type.String)
    calls { owner(ALERT_DIALOG_BUILDER); name("setNegativeButton") }
    calls { owner(ALERT_DIALOG_BUILDER); name("setOnCancelListener") }
    calls { owner(ALERT_DIALOG_BUILDER); name("create") }
    calls { owner(ALERT_DIALOG); name("show") }
}

// The dialog is stashed in a field and read back to be shown; that read is what names the register.
private val dialogShown = viewerDiscretionDialog
    .point("dialogShown") { opcode(Opcode.IGET_OBJECT); field { type(ALERT_DIALOG) } }
    .captureAs("dialog")
    .next { invokeVirtual { owner(ALERT_DIALOG); name("show") } }

// The modern dialog: the same method builds either style, and shows whichever it built elsewhere.
private val modernDialogBuilder = method("modernDialogBuilder") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    returns(Type.Void)
    params()
    calls { owner(ALERT_DIALOG_BUILDER); name("setIcon") }
    calls { owner(ALERT_DIALOG_BUILDER); name("create") }
}

// The first thing the method does is ask whether the modern style is available.
private val modernDialogChosen = modernDialogBuilder
    .point("modernDialogChosen") { opcode(Opcode.MOVE_RESULT) }
    .captureAs("modern", Type.Boolean)

// Nothing here shows the plain dialog, so it is confirmed as soon as it exists.
private val modernDialogCreated = modernDialogBuilder
    .point("modernDialogCreated") { invokeVirtual { owner(ALERT_DIALOG_BUILDER); name("create") } }
    .next { resultOf(ALERT_DIALOG) }
    .captureAs("dialog", ALERT_DIALOG)
