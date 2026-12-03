// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import android.util.Log
import app.reseam.discord.phoenix.Permissions
import app.reseam.discord.phoenix.discord.BitwisePermissionFlags
import app.reseam.discord.phoenix.discord.ChannelType
import app.reseam.discord.phoenix.rest.GetCurrentGuildMember
import app.reseam.discord.phoenix.rest.GetUser
import app.reseam.discord.phoenix.rest.ListGuildChannels
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.snowflakeTime
import app.reseam.discord.phoenix.ui.Copy
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.copy
import app.reseam.discord.phoenix.ui.hidden
import app.reseam.discord.phoenix.ui.role
import app.reseam.discord.phoenix.ui.text
import app.reseam.discord.phoenix.ui.view
import java.text.DateFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

// A server's sheet: its action tabs, then groups of rows, one of them holding switches.
private val SWITCH_GROUP = view { child(SWITCH_ROW) }
private val SUBTITLED_SWITCH = view { matching(SWITCH_ROW); contains(ROW_SUBTITLE) }
private val SEPARATOR = view { follows(SWITCH_ROW) }
private val SERVER_SHEET = view { kind("sheet"); contains(view { accessibilityId("tab-notifications") }) }
private val SHEET_GROUPS = view { child(SWITCH_GROUP); within(SERVER_SHEET) }
private val VERIFICATION_LEVELS = listOf("None", "Low", "Medium", "High", "Highest")

// A details group after the server sheet's own, its rows copied from Discord's switch rows with a subtitle.
internal object ServerDetails {
    @Volatile private var opening: String? = null
    private val sheets = ConcurrentHashMap<Int, String>()
    private val details = ConcurrentHashMap<String, List<Pair<String, String>>>()
    private val loading = ConcurrentHashMap.newKeySet<String>()

    init {
        OpenServer.follow()
        // From the rail's menu the sheet is that server's, from anywhere else the open server's.
        Views.on(RAIL_MORE_OPTIONS, "press") { row, _ ->
            opening = ServerItem.keyAround(row)
            true
        }
        Views.append(SHEET_GROUPS) { groups -> detailsOf(serverOf(groups))?.let { group(groups, it) } }
    }

    private fun serverOf(groups: View) = sheets.getOrPut(groups.id) { opening.also { opening = null } ?: OpenServer.id!! }

    // Null until the details are in, which redraws the sheet.
    private fun detailsOf(server: String) = details[server] ?: null.also { load(server) }

    private fun load(server: String) {
        if (!loading.add(server)) return
        GuildData.guild(server).thenCompose { guild ->
            val member = Rest.get(GetCurrentGuildMember, server)
            val channels = Rest.get(ListGuildChannels, server)
            val owner = Rest.get(GetUser, guild.ownerId)
            member.thenCombine(channels) { member, channels ->
                channels.body.count { it.type != ChannelType.GUILD_CATEGORY && BitwisePermissionFlags.VIEW_CHANNEL in Permissions.of(guild, member.body, it) } to member
            }.thenCombine(owner) { (channels, member), owner ->
                listOfNotNull(
                    "Owner" to "@${owner.body.username}",
                    "Created" to date(snowflakeTime(server)),
                    "Joined" to date(isoTime(member.body.joinedAt)),
                    guild.approximateMemberCount?.let { "Members" to NumberFormat.getIntegerInstance().format(it) },
                    "Roles" to guild.roles.size.toString(),
                    "Channels" to channels.toString(),
                    "Boosts" to "${guild.premiumSubscriptionCount} (level ${guild.premiumTier.value})",
                    "Verification" to VERIFICATION_LEVELS[guild.verificationLevel.value.toInt()],
                    "Server ID" to server,
                )
            }
        }.whenComplete { rows, error ->
            if (rows != null) {
                details[server] = rows
                Views.refresh()
            } else {
                loading.remove(server)
                Log.w("Reseam", "server details: cannot load $server", error)
            }
        }
    }

    private fun date(millis: Long) = DateFormat.getDateInstance(DateFormat.LONG).format(Date(millis))

    private fun group(groups: View, rows: List<Pair<String, String>>): Copy {
        val group = groups.find(SWITCH_GROUP)!!
        val row = group.find(SUBTITLED_SWITCH)!!
        val separator = group.find(SEPARATOR)!!
        return copy(
            group,
            rows.flatMapIndexed { index, (label, value) ->
                listOfNotNull(
                    copy(separator).takeIf { index > 0 },
                    copy(row) {
                        edit(row) {
                            accessibilityLabel = "$label, $value"
                            role = "text"
                        }
                        edit(ROW_TITLE) { text = label }
                        edit(ROW_SUBTITLE) { text = value }
                        edit(ROW_TRAILING) { hidden = true }
                    },
                )
            },
        )
    }
}

// Discord's times carry microseconds, which SimpleDateFormat would read as milliseconds.
private fun isoTime(time: String): Long =
    checkNotNull(SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.ROOT).parse(time.replace(Regex("""\.\d+"""), ""))).time
