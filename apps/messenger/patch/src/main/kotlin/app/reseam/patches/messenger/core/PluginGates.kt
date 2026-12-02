// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.core

import app.reseam.patch.MethodsTarget
import app.reseam.patch.Type
import app.reseam.patch.methods

/**
 * The checks that decide whether Messenger builds an optional plugin, found by a name the check loads: its kill
 * switch, its implementation class or that class's trace name. Answering false is the plugin's own disabled path.
 */
fun pluginGates(name: String): MethodsTarget = methods("plugin $name") {
    strings(name)
    returns(Type.Boolean)
}
