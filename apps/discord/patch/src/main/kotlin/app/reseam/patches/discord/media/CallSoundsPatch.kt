// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.media

import app.reseam.discord.sounds.bindings.CallSounds
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD

private const val STORAGE_FILES = 0

// Google Play delivers the sounds only to the original app.
val callSounds = patch(DiscordPatchStrings.callSounds) {
    description(DiscordPatchStrings.callSoundsDescription)
    compatibleWith(DISCORD)

    execute {
        appEntry { CallSounds.load(application) }
        packLocation.before {
            val folder = CallSounds.folder(param(0))
            whenNotNull(folder) {
                returnValue(newInstance(location.descriptor, proto(Type.Void, Type.Int, Type.String, Type.String), int(STORAGE_FILES), folder, folder))
            }
        }
    }
}

private val location = klass("playPackLocation") { strings("AssetPackLocation{packStorageMethod=") }

private val packLocation = method("playPackLocationOf") {
    inClass(klass("playPacks") { strings("AssetPackManager") })
    params(Type.String)
    returns(location.descriptor)
}
