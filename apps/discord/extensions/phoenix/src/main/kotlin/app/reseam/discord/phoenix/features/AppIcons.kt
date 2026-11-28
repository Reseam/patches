// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import android.util.Log
import app.reseam.discord.phoenix.host.AppIcon
import app.reseam.discord.phoenix.host.Host
import app.reseam.discord.phoenix.string
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilitySelected
import app.reseam.discord.phoenix.ui.copy
import app.reseam.discord.phoenix.ui.hidden
import app.reseam.discord.phoenix.ui.view
import app.reseam.discord.phoenix.wire
import app.reseam.discord.phoenix.host.event.AppIcon as AppIconResult

private const val DEFAULT_ICON = "AppIcon"

/**
 * Every icon sets itself through Discord's own AppIcon module, with no Nitro check. Phoenix believes
 * the default is set, so the radio follows the icon set here instead of Phoenix's.
 */
internal object AppIcons {
    @Volatile private var chosen: String? = null
    private val label = view { child(TEXT) }
    private val content = AppIconRow.part(view { child(label) })
    private val radio = AppIconRow.part(view { follows(label) })

    init {
        Views.hide(view { kind("stack"); contains(icon("ic_mana_nitro_wheel")); follows(view { contains(AppIconRow.match) }) })
        Views.on(AppIconRow, "press") { _, id, _ ->
            Host.request(AppIcon.Set, AppIconResult, AppIconResult::id, { request -> AppIcon.Set(id, request) }) { result ->
                result.error?.let { Log.w("Reseam", "app icon: $it") }
            }
            chosen = id
            Views.refresh()
            false
        }
        // Phoenix puts back a Nitro icon it finds set, so it is only ever told of the default.
        Host.onReply(AppIcon.Current) { _, reply ->
            chosen = reply["id"]!!.string()
            reply["id"] = wire(DEFAULT_ICON)
        }
        Views.edit(AppIconRow) { icon -> chosen?.let { accessibilitySelected = icon == it } }
        Views.edit(radio) { icon -> chosen?.let { hidden = icon != it } }
        Views.append(content) { content, icon ->
            if (icon != chosen || content.findAll(radio.match).any { !it.copied }) return@append null
            Views.all(radio.match).firstOrNull { !it.copied }?.let { template -> copy(template) { edit(template) { hidden = false } } }
        }
    }
}
