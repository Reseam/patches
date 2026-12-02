// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.metaai

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.MetaAiSettings
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.THREAD_KEY
import app.reseam.patches.messenger.core.disablePlugin
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.pluginGates
import app.reseam.patches.messenger.core.pluginOverrides
import app.reseam.patches.messenger.core.signatureCheck
import app.reseam.patches.messenger.inbox.hideInboxUnit
import app.reseam.patches.messenger.inbox.hideSearchSection
import app.reseam.patches.messenger.inbox.inboxUnits
import app.reseam.patches.messenger.inbox.searchSections
import app.reseam.patches.messenger.navigation.bottomTabs
import app.reseam.patches.messenger.navigation.hideTab

private val AI_PLUGINS = listOf(
    "messaging.aibot.tab.tabcontent.MetaAiTabContentImplementation",
    "com.facebook.messaging.aiagent.plugins.tab.AiagentTabKillSwitch",
    "com.facebook.messaging.inbox.tab.plugins.core.tabtoolbarbutton.aihomebutton.aihometoolbarbutton.AiHomeButtonTabButtonImplementation",
    "com.facebook.messaging.navigation.plugins.aicreationfolder.folderitem.AiCreationFolderItem",
    "com.facebook.messaging.navigation.plugins.aihomefolder.folderitem.AiHomeFolderItem",
    "com.facebook.messaging.search.aiagent.plugins.implementations.SearchAiagentImplementationsKillSwitch",
    "com.facebook.messaging.aibot.plugins.inlinenux.AibotInlinenuxKillSwitch",
)

private val AI_SEARCH_SECTIONS = listOf(
    "NULL_STATE_AI_BOTS",
    "NULL_STATE_SEE_ALL_AI_BOTS",
    "NULL_STATE_AI_AGENT_PROMPTS",
    "META_AI_SNIPPET",
    "AI_BOTS_PICKER",
)

private val AI_STICKER_PLUGINS = listOf(
    "com.facebook.stickers.keyboardls.generatedtab.plugins.core.tabs.GeneratedTabImplementation",
    "messaging.suggestedkeyboard.core.composer.rows.genai.GenAiSearchSuggestedRow",
)

// The Imagine supplier also adds Everyone, Location and other rows, so it stays.
private val AI_MENTION_SUPPLIERS = listOf(
    "com.facebook.messaging.aibot.plugins.core.mentionai.MentionAiRowSupplier",
    "com.facebook.messaging.communitymessaging.ai.plugins.mentionrowsupplier.CommunityAiRowSupplier",
)

val hideMetaAi = patch(MessengerPatchStrings.hideMetaAi) {
    description(MessengerPatchStrings.hideMetaAiDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, bottomTabs, inboxUnits, searchSections, pluginOverrides)
    settings(messengerSettings, section(MessengerSettingsPages.MetaAi, MessengerStrings.sectionMetaAi, MetaAiSettings.hideMetaAi, MetaAiSettings.hideAiStickerTools))

    execute {
        hideTab("AI", MetaAiSettings.hideMetaAi)
        hideTab("MUSE", MetaAiSettings.hideMetaAi)
        hideInboxUnit("CATCH_UP_BANNER", MetaAiSettings.hideMetaAi)
        AI_SEARCH_SECTIONS.forEach { hideSearchSection(it, MetaAiSettings.hideMetaAi) }
        AI_MENTION_SUPPLIERS.forEach { disablePlugin(it, MetaAiSettings.hideMetaAi) }
        gate(MetaAiSettings.hideMetaAi) {
            AI_PLUGINS.forEach { plugin -> pluginGates(plugin).forEach { alwaysReturn(false) } }
            // A component that renders nothing.
            floatingButton.alwaysReturnNull()
            unreadSummary.alwaysReturn(false)
        }
        gate(MetaAiSettings.hideAiStickerTools) {
            AI_STICKER_PLUGINS.forEach { plugin -> pluginGates(plugin).forEach { alwaysReturn(false) } }
        }
    }
}

private val floatingButton = method("aiFloatingButton") { strings("AiFabComponent") }

private val unreadSummary = method("aiUnreadSummary") {
    params(
        THREAD_KEY,
        "com.facebook.xapp.messaging.capability.vector.Capabilities",
        Type.Long,
        Type.Boolean,
        Type.Boolean,
    )
    returns(Type.Boolean)
}
