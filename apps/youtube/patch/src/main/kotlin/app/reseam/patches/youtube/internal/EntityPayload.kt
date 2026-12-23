// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.method

/** Unpacks an entity the server sent beside a page, such as a comment's text, before the app stores it. */
internal val entityPayload = method("entity payload") {
    strings("There can be only one field in EntityMutationPayload")
    returns("[B")
}
