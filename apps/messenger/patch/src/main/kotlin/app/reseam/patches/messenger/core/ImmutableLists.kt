// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.core

import app.reseam.patch.CodeScope
import app.reseam.patch.ValueRef
import app.reseam.patch.proto

fun CodeScope.emptyList(): ValueRef = callStatic(IMMUTABLE_LIST, "of", proto(IMMUTABLE_LIST))
