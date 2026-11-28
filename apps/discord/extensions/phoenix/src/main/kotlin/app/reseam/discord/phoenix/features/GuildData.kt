// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.discord.Guild
import app.reseam.discord.phoenix.discord.GuildMember
import app.reseam.discord.phoenix.rest.GetGuild
import app.reseam.discord.phoenix.rest.GetGuildMember
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.Views
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap

// Guild data Phoenix keeps only in its cache, fetched once a session and shared by the server features.
internal object GuildData {
    private val guilds = ConcurrentHashMap<String, CompletableFuture<Guild>>()
    private val members = ConcurrentHashMap<Pair<String, String>, CompletableFuture<GuildMember>>()
    private val loading = ConcurrentHashMap.newKeySet<Pair<String, String>>()

    fun guild(id: String): CompletableFuture<Guild> = guilds.computeIfAbsent(id) {
        Rest.get(GetGuild, id, query = mapOf("with_counts" to "true")).thenApply { it.body }
            .whenComplete { _, error -> if (error != null) guilds.remove(id) }
    }

    // The guild and the user's membership once both are in; until then null, and views redraw when they arrive.
    fun memberOf(server: String, user: String): Pair<Guild, GuildMember>? {
        val guild = guild(server)
        val member = members.computeIfAbsent(server to user) { Rest.get(GetGuildMember, server, user).thenApply { it.body } }
        if (!guild.isDone || !member.isDone) {
            if (loading.add(server to user)) CompletableFuture.allOf(guild, member).whenComplete { _, _ -> Views.refresh() }
            return null
        }
        return if (guild.isCompletedExceptionally || member.isCompletedExceptionally) null else guild.join() to member.join()
    }

    fun inOpenServer(user: String) = OpenServer.id?.let { memberOf(it, user) }
}
