// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.screenshots

import app.reseam.patch.PatchRuntime
import app.reseam.patches.bundle.redirectInstanceCalls
import app.reseam.screenshots.bindings.SecureFlags

/** Sends every call that can mark a window secure through [SecureFlags], and returns how many it changed. */
fun PatchRuntime.clearSecureFlags(): Int = with(SecureFlags) {
    bytecode.redirectInstanceCalls(addFlags, setFlags, setAttributes, addWindow, updateWindow, addView, updateViewLayout, setSecure)
}
