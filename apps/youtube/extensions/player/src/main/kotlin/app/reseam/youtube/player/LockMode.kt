// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.player

import app.reseam.runtime.Export
import java.lang.ref.WeakReference

private val lockedStates =
    setOf("LOCK_MODE_STATE_ENUM_LOCKED", "LOCK_MODE_STATE_ENUM_CAN_UNLOCK", "LOCK_MODE_STATE_ENUM_UNLOCK_EXPANDED")

/** YouTube's "Lock screen", which keeps touches from the player until it is unlocked. */
object LockMode {
    @Volatile private var lockMode = WeakReference<Any>(null)

    val isLocked: Boolean
        get() = lockMode.get()?.let(::state)?.name in lockedStates

    @Export
    @JvmStatic
    fun setLockMode(lockMode: Any) {
        this.lockMode = WeakReference(lockMode)
    }

    fun lock() {
        lockMode.get()?.let(::lock)
    }

    // The lock mode class is obfuscated, so the lock mode patch writes these bodies.
    @Export @JvmStatic external fun lock(lockMode: Any)

    @Export @JvmStatic external fun state(lockMode: Any): Enum<*>?
}
