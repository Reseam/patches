// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.core

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.proto

internal const val BOXED_BOOLEAN = "java.lang.Boolean"

internal fun CodeScope.boxed(value: Boolean): ValueRef =
    callStatic(BOXED_BOOLEAN, "valueOf", proto(BOXED_BOOLEAN, Type.Boolean), bool(value))
