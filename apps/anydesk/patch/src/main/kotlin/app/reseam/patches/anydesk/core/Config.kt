// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.core

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.settings.GateScope

fun GateScope.overrideConfig(key: String, enabled: Boolean) {
    readInt.before { whenKey(key) { returnValue(int(if (enabled) 1 else 0)) } }
    readBoolean.before { whenKey(key) { returnValue(bool(enabled)) } }
}

private fun CodeScope.whenKey(key: String, block: CodeScope.() -> Unit) =
    whenTrue(param(0).field(keyName).callVirtual(Type.String, "equals", "(Ljava/lang/Object;)Z", string(key)), block)

private val readInt = method("readInt") { calls { name("jniGetConfigInt") } }

private val readBoolean = method("readBoolean") { calls { name("jniGetConfigBool") } }

private val keyName = readInt.field("keyName") { type(Type.String) }
