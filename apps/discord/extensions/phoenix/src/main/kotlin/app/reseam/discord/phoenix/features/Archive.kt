// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.history.MessageArchive
import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.bridge.application
import app.reseam.discord.phoenix.rest.Logout1
import app.reseam.discord.phoenix.rest.Rest

// Kept deleted messages and edit history, saved across restarts and forgotten when the account logs out.
internal val archive: MessageArchive by lazy {
    MessageArchive.of(application).also { saved -> Phoenix.ungated { Rest.edit(Logout1) { saved.clear() } } }
}
