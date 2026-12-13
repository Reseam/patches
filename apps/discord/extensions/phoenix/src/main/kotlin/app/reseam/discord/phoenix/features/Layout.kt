// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Layout")

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Messages
import app.reseam.discord.phoenix.Phoenix
import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.discord.MessageType
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.MessageReactionAdd
import app.reseam.discord.phoenix.rest.GetQuestPlacement
import app.reseam.discord.phoenix.rest.ListCurrentUserQuests
import app.reseam.discord.phoenix.rest.ListGuildTopEmojis
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.KeyedIds
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.ViewMatch
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityHidden
import app.reseam.discord.phoenix.ui.backgroundGradientAxis
import app.reseam.discord.phoenix.ui.hidden
import app.reseam.discord.phoenix.ui.view
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap

private val NITRO_ICON = icon("ic_mana_nitro_wheel")
private val SHOP_ICON = icon("ic_mana_shop")
private val QUESTS_ICON = icon("ic_mana_quests")
private const val PROFILE_NITRO = "profile-upsell-premium"
private const val PROFILE_SHOP = "profile-upsell-shop"
private val GIFT_ART = listOf("bg_light", "bg_dark").map { icon("rn_gift_embed_$it") } + listOf("light", "dark").map { icon("rn_media_poop_$it") }
private val ThemeSwatch = KeyedIds("settings.appearance.theme:")
private val EXPRESSION_LIST = view { kind("list"); contains(view { accessibilityIdStartingWith("expression.") }) }
private val EMOJI_OR_STICKER = Regex("^https://(cdn|media)\\.discordapp\\.(com|net)/(emojis|stickers)/")

@Export
fun hideLinkCards(gate: Gate) = gate {
    Messages.edit { message -> message.embeds.removeAll { !EMOJI_OR_STICKER.containsMatchIn(it.url.orEmpty()) } }
}

@Export
fun hideReactions(gate: Gate) = gate {
    Messages.edit { it.reactions = null }
    Gateway.drop(MessageReactionAdd)
}

@Export
fun hideReplyPreviews(gate: Gate) = gate {
    // Phoenix rebuilds a reply's preview from its reference, so replies become plain messages.
    Messages.edit { message ->
        if (message.type != MessageType.REPLY) return@edit
        message.referencedMessage = null
        message.messageReference = null
        message.type = MessageType.DEFAULT
    }
}

@Export
fun hideActivityInvites(gate: Gate) = gate {
    Messages.edit { message ->
        message.activity = null
        message.application = null
    }
}

@Export
fun hideQuests(gate: Gate) = gate {
    Rest.onResponse(ListCurrentUserQuests) { it.body.quests.clear() }
    Rest.onResponse(GetQuestPlacement) { it.body.quest = null }
    hideRow(settingsRow(QUESTS_ICON), gate)
    Views.hide(profileTab(QUESTS_ICON))
}

@Export
fun hideGiftButton(gate: Gate) = gate {
    Views.hide(view { accessibilityId("composer.gift") })
}

@Export
fun hideNitroButtons(gate: Gate) = gate {
    ProfileUpsell.hide(PROFILE_NITRO, gate)
    hideRow(settingsRow(NITRO_ICON), gate)
    Views.hide(profileTab(NITRO_ICON))
}

@Export
fun hideShopEntry(gate: Gate) = gate {
    ProfileUpsell.hide(PROFILE_SHOP, gate)
    hideRow(settingsRow(SHOP_ICON), gate)
    Views.hide(profileTab(SHOP_ICON))
}

// A gift card in chat holds Discord's gift ids or gift art, whatever state the code is in.
@Export
fun hideGiftCards(gate: Gate) = gate {
    (listOf(view { accessibilityIdStartingWith("gift-embed") }) + GIFT_ART).forEach { part ->
        Views.hide(view { kind("stack"); within(MESSAGE_ROW); contains(part) })
    }
}

// The Nitro banner Discord shows in a group DM, offering a larger member limit.
@Export
fun hideGroupChatPromotion(gate: Gate) = gate {
    Views.hide(view { accessibilityId("gdm-banner") })
}

// The Get Nitro banner under emoji and sticker search results.
@Export
fun hidePickerPromotions(gate: Gate) = gate {
    Views.hide(view { child(view { on("press"); contains(NITRO_ICON) }); within(EXPRESSION_LIST) })
}

// The picker shows a server's top emoji only when Discord has some for it.
@Export
fun hideTopServerEmoji(gate: Gate) = gate {
    Rest.answer(ListGuildTopEmojis) { it.respond { items = mutableListOf() } }
}

// The App Theme preview, a sample DM list beside the theme swatches, opens with a row of activity cards.
@Export
fun hideThemeActivityPreviews(gate: Gate) = gate {
    val preview = view { kind("scroll"); has(View::accessibilityHidden, true); within(view { contains(ThemeSwatch.match) }) }
    Views.hide(view { kind("hscroll"); within(preview) })
}

@Export
fun hideContactSyncPrompt(gate: Gate) = gate {
    Views.hide(view { accessibilityId("add-friends-find") })
}

private fun profileTab(icon: ViewMatch) = view { on("press"); within(view { accessibilityId("you-nav") }); contains(icon) }

// The profile's upsell card offers Nitro and the Shop; it goes once neither button is left.
private object ProfileUpsell {
    private val hiding = ConcurrentHashMap<String, Gate>()
    private val card = view { has(View::backgroundGradientAxis, "vertical"); contains(view { accessibilityId(PROFILE_NITRO) }); contains(view { accessibilityId(PROFILE_SHOP) }) }

    init {
        Phoenix.ungated { Views.edit(card) { if (hiding.size == 2 && hiding.values.all(Gate::enabled)) hidden = true } }
    }

    fun hide(button: String, gate: Gate) {
        hiding[button] = gate
        Views.hide(view { child(view { accessibilityId(button) }) })
    }
}
