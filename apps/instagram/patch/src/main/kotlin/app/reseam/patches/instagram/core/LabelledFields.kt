// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.core

import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.point

internal fun labelledBoolean(toString: MethodTarget, label: String) =
    toString.point { string(label); then(within = 6) { invokeVirtual { name("append"); params(Type.Boolean) } } }
        .writer(1)
        .field(label.trim(',', ' ', '='))
