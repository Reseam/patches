// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.media

import app.reseam.messenger.media.bindings.ComposerApps
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patches.messenger.core.FRAGMENT
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.composeFragment

private const val GALLERY_PICK = 1112

// Remembers the open compose screen and turns results of the phone's apps into Messenger's own gallery result.
val composerApps = patch {
    compatibleWith(MESSENGER)

    execute {
        composeResume.after { ComposerApps.composeShown(thisObject) }
        composeResult.before { whenTrue(ComposerApps.cameraResult(thisObject, param(0), param(1))) { returnVoid() } }
        ComposerApps.startForResult.implement {
            param(0).cast(FRAGMENT).callVirtual(FRAGMENT, "startActivityForResult", proto(Type.Void, "android.content.Intent", Type.Int), param(1), param(2))
            returnVoid()
        }
        ComposerApps.contextOf.implement { returnValue(param(0).cast(FRAGMENT).callVirtual(FRAGMENT, "getContext", proto(Type.Context))) }
        ComposerApps.deliver.implement {
            param(0).cast(composeResult.owner).call(composeResult, int(GALLERY_PICK), int(-1), param(1))
            returnVoid()
        }
    }
}

private val composeResume = method("composeResume") { inClass(composeFragment); name("onResume"); params() }

private val composeResult = method("composeResult") { inClass(composeFragment); name("onActivityResult"); params(Type.Int, Type.Int, "android.content.Intent") }
