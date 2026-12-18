// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.CodeScope
import app.reseam.patch.MethodTarget
import app.reseam.patch.PointTarget
import app.reseam.patch.ValueRef
import app.reseam.patch.point

// Adds an element next to one of X's by repeating the call that draws it with some arguments changed,
// so the rest, Compose's flags included, stays X's own.

/** The parameters of Compose's padding(start, top, end, bottom) to leave at 0. */
const val PADDING_MASK_VERTICAL = 0b1010
const val PADDING_MASK_ALL_BUT_END = 0b1011

fun PointTarget.captureArguments(callee: MethodTarget): PointTarget =
    callee.parameterTypes.indices.fold(this) { point, i -> point.captureArgumentAs("argument$i", i) }

fun CodeScope.capturedArguments(callee: MethodTarget): List<ValueRef> =
    callee.parameterTypes.indices.map { capture("argument$it") }

/** This argument list with [value] for each parameter of [type]. */
fun List<ValueRef>.with(callee: MethodTarget, type: String, value: ValueRef): List<ValueRef> =
    mapIndexed { i, argument -> if (callee.parameterTypes[i] == type) value else argument }
