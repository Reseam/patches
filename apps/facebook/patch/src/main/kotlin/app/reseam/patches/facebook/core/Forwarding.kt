// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.core

import app.reseam.patch.CodeScope
import app.reseam.patch.MethodTarget
import app.reseam.patch.ValueRef

/** This method's parameters from [first] on, cast to [target]'s parameter types, to call [target] with them. */
fun CodeScope.forwardedParams(target: MethodTarget, first: Int = 0): Array<ValueRef> =
    target.parameterTypes.mapIndexed { i, type -> param(first + i).cast(type) }.toTypedArray()
