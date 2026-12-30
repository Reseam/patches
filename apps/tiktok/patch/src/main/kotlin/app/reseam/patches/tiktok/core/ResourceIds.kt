// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.core

import app.reseam.patch.PatchRuntime

internal fun PatchRuntime.resourceId(type: String, name: String): Int =
    resources.id(type, name)?.toInt() ?: error("The app has no $type/$name")
