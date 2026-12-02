// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.inbox

import app.reseam.patch.PatchRuntime
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.messenger.core.IMMUTABLE_LIST
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.emptyList

private class HiddenUnit(val key: String, val setting: ToggleSetting)

private val hiddenUnits = RunList<HiddenUnit>()

/** Leaves the Chats unit [key], such as FRIEND_REQUESTS, empty while [setting] is on. Requires [inboxUnits]. */
fun PatchRuntime.hideInboxUnit(key: String, setting: ToggleSetting) = hiddenUnits.add(HiddenUnit(key, setting))

val inboxUnits = patch {
    compatibleWith(MESSENGER)

    afterDependents {
        unitItems.after {
            hiddenUnits.values.forEach { unit ->
                whenTrue(string(unit.key).callVirtual(Type.String, "equals", proto(Type.Boolean, Type.Object), param(0))) {
                    whenEnabled(unit.setting) { returnValue(emptyList()) }
                }
            }
        }
    }
}

// The Chats list asks one supplier per unit for its rows.
private val unitItems = method("unitItems") {
    strings("FRIEND_REQUESTS", "GROWTH_PROMOTION_UNIT")
    params(Type.String)
    returns(IMMUTABLE_LIST)
}
