// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import app.reseam.bundle.showToast
import app.reseam.discord.phoenix.bridge.application
import app.reseam.discord.phoenix.rest.GetUserProfile
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.ViewMatch
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.on
import app.reseam.discord.phoenix.ui.selectable
import app.reseam.discord.phoenix.ui.spans
import app.reseam.discord.phoenix.ui.text
import app.reseam.discord.phoenix.ui.view
import app.reseam.discord.settings.DiscordStrings

private val BIO = view { matching(TEXT); has(View::selectable, false); within(view { accessibilityId("profile-tab-pages") }) }
private val STATUS = view { matching(TEXT); on("textTruncated"); within(view { accessibilityId("profile-scroll") }) }

private const val IMAGE_PLACEHOLDER = "\uFFFC"

// Copies a profile's bio and custom status on a long press.
internal object ProfileText {
    // Phoenix asks for a profile each time it opens one, so the latest is the one on screen.
    @Volatile private var bio = ""

    init {
        Rest.onResponse(GetUserProfile) { profile ->
            bio = profile.body.run { guildMemberProfile?.bio?.ifEmpty { null } ?: userProfile.bio.orEmpty() }
        }
        onLongPress(view { child(BIO) }) { copy(bio) }
        onLongPress(view { child(STATUS) }) { status -> copy(status.find(STATUS)!!.writtenText) }
    }

    private fun onLongPress(target: ViewMatch, action: (View) -> Unit) {
        Views.edit(target) { on = on.orEmpty() + "longPress" }
        Views.on(target, "longPress") { view, _ ->
            action(view)
            false
        }
    }

    private fun copy(text: String) {
        if (text.isEmpty()) return
        application.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, text))
        // Android 13 and later show the copied text themselves.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) application.showToast(DiscordStrings.copied)
    }

    private val View.writtenText
        get() = (text ?: spans.orEmpty().joinToString("") { it.text.orEmpty() }).replace(IMAGE_PLACEHOLDER, "").trim()
}
