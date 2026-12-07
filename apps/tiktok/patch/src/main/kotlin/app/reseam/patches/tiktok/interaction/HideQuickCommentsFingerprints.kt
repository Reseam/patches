// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.method

// VideoQuickCommentAssem binds the quick comment bar to its video here.
internal val quickCommentBind =
    method("quickCommentBind") { strings("[onBind] reset revisitAfterUnselected old=") }
