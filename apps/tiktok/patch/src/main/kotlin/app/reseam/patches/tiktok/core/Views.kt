// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.core

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.proto

internal const val GONE = 8

internal fun CodeScope.hide(view: ValueRef) =
    view.callVirtual(Type.View, "setVisibility", proto(Type.Void, Type.Int), int(GONE))
