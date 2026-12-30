// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.youtube.player.bindings.LockMode

/** Lets extensions read and set YouTube's "Lock screen". */
val lockModeHook = patch {
    compatibleWith(YOUTUBE)

    execute {
        lockModeConstructor.after { LockMode.setLockMode(thisObject) }
        LockMode.lock.implement {
            param(0).cast(lockMode.descriptor).call(setLockModeState, staticField(locked), bool(false))
            returnVoid()
        }
        LockMode.state.implement {
            returnValue(param(0).cast(lockMode.descriptor).fieldOfType(lockModeState.descriptor))
        }
    }
}

// Holds what the player menu's "Lock screen" and the unlock button switch.
private val lockMode = klass("lock mode") { strings("/youtube/app/watch/lock_mode_state_entity_key") }

private val lockModeConstructor = lockMode.methods("lock mode constructor") {
    flags(AccessFlags.CONSTRUCTOR)
    custom { !isStatic }
}.single { true }

private val lockModeState = klass("lock mode state") { enumConstants("LOCK_MODE_STATE_ENUM_LOCKED") }

private val locked = lockModeState.enumConstant("LOCK_MODE_STATE_ENUM_LOCKED")

private val setLockModeState = method("set lock mode state") {
    inClass(lockMode)
    flags(AccessFlags.PUBLIC)
    params(lockModeState.descriptor, Type.Boolean)
    returns(Type.Void)
}
