// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.method

// Logs itself as refreshShortcuts, but it is the one that builds and publishes the shortcut list.
internal val publishAppShortcuts =
    method("publishShortcuts") { strings("refreshShortcuts, needRefresh: ") }

internal val refreshAppShortcuts =
    method("refreshShortcuts") { strings("refreshIfNotWhenColdBoot, ") }
