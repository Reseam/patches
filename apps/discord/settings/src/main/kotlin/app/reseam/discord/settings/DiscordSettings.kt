// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.action
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object DiscordSettings : SettingsGroup(DiscordStrings) {
    val addSourceCards by toggle(default = true, icon = Vector.lucide("package-plus"))
    val aiTranslatorAddress by text(default = "https://openrouter.ai/api/v1", icon = Vector.lucide("link"))
    val aiTranslatorKey by text(default = "", icon = Vector.lucide("key-round"), showValue = false)
    val aiTranslatorModel by text(default = "openrouter/auto", icon = Vector.lucide("brain"))
    val allowRegionBlockedVideo by toggle(default = false, icon = Vector.lucide("video"))
    val appLock by toggle(default = false, icon = Vector.lucide("lock"), takesEffect = TakesEffect.IMMEDIATELY)
    val appLockDelay by
        choice(
            default = "0",
            choices = listOf(
                Choice("0", DiscordStrings.appLockDelayNone),
                Choice("60", DiscordStrings.appLockDelayOneMinute),
                Choice("300", DiscordStrings.appLockDelayFiveMinutes),
                Choice("900", DiscordStrings.appLockDelayFifteenMinutes),
            ),
            icon = Vector.lucide("timer"),
            takesEffect = TakesEffect.IMMEDIATELY,
        )
    val badgeVault by toggle(default = false, icon = Vector.lucide("award"))
    val betterStreamQuality by toggle(default = true, icon = Vector.lucide("monitor-up"))
    val betterVideoQuality by toggle(default = false, icon = Vector.lucide("video"))
    val blockAnalytics by toggle(default = true, icon = Vector.lucide("eye-off"))
    val blockCrashReports by toggle(default = true, icon = Vector.lucide("bug-off"))
    val chatAnimationSwitch by toggle(default = false, icon = Vector.lucide("sparkles"))
    val cleanOutgoingLinks by toggle(default = true, icon = Vector.lucide("link"))
    val coloredNames by toggle(default = true, icon = Vector.lucide("at-sign"))
    val copyProfileText by toggle(default = true, icon = Vector.lucide("copy"))
    val customThemes by toggle(default = true, icon = Vector.lucide("swatch-book"))
    val themes by action(icon = Vector.lucide("palette"))
    val chooseTheme by action(icon = Vector.lucide("palette"))
    val importTheme by action(icon = Vector.lucide("file-input"))
    val defaultToPhoenix by toggle(default = false, icon = Vector.lucide("rocket"))
    val deleteWithoutConfirmation by toggle(default = false, icon = Vector.lucide("trash"))
    val developerMenu by toggle(default = false, icon = Vector.lucide("square-terminal"))
    val disableCallIdle by toggle(default = true, icon = Vector.lucide("timer-off"))
    val disableIdleStatus by toggle(default = false, icon = Vector.lucide("moon"))
    val disableMessageSwipes by toggle(default = false, icon = Vector.lucide("move-horizontal"))
    val draftPreview by toggle(default = true, icon = Vector.lucide("message-square"))
    val favoriteAnyMedia by toggle(default = true, icon = Vector.lucide("star"))
    val forgetDeletedOnRestart by toggle(default = false, icon = Vector.lucide("timer-reset"))
    val freemoji by toggle(default = true, icon = Vector.lucide("face-slightly-smiling"))
    val fullSearchDates by toggle(default = true, icon = Vector.lucide("calendar-search"))
    val giphySearch by toggle(default = false, icon = Vector.lucide("image-play"))
    val hideActivityInvites by toggle(default = false, icon = Vector.lucide("gamepad-2"))
    val hideBlockedMessages by toggle(default = false, icon = Vector.lucide("ban"))
    val hideContactSyncPrompt by toggle(default = true, icon = Vector.lucide("contact"))
    val hideGiftButton by toggle(default = true, icon = Vector.lucide("gift"))
    val hideGiftCards by toggle(default = false, icon = Vector.lucide("ticket"))
    val hideGroupChatPromotion by toggle(default = true, icon = Vector.lucide("users"))
    val hideLinkCards by toggle(default = false, icon = Vector.lucide("link-2-off"))
    val hideMessageMenuApps by toggle(default = false, icon = Vector.lucide("bot"))
    val hideMessageMenuBookmark by toggle(default = false, icon = Vector.lucide("bookmark"))
    val hideMessageMenuCopyLink by toggle(default = false, icon = Vector.lucide("link"))
    val hideMessageMenuCreateThread by toggle(default = false, icon = Vector.lucide("messages-square"))
    val hideMessageMenuForward by toggle(default = false, icon = Vector.lucide("forward"))
    val hideMessageMenuMarkUnread by toggle(default = false, icon = Vector.lucide("mail-open"))
    val hideMessageMenuMention by toggle(default = false, icon = Vector.lucide("at-sign"))
    val hideMessageMenuReminder by toggle(default = false, icon = Vector.lucide("alarm-clock"))
    val hideNitroButtons by toggle(default = true, icon = Vector.lucide("zap-off"))
    val hidePickerPromotions by toggle(default = true, icon = Vector.lucide("search-x"))
    val hideQuests by toggle(default = true, icon = Vector.lucide("trophy"))
    val hideReactions by toggle(default = false, icon = Vector.lucide("face-slightly-smiling-plus"))
    val hideReplyPreviews by toggle(default = false, icon = Vector.lucide("reply"))
    val hideSettingsMenuAcknowledgements by toggle(default = false, icon = Vector.lucide("info"))
    val hideSettingsMenuClips by toggle(default = false, icon = Vector.lucide("clapperboard"))
    val hideSettingsMenuFamilyCenter by toggle(default = false, icon = Vector.lucide("users"))
    val hideSettingsMenuScanQrCode by toggle(default = false, icon = Vector.lucide("qr-code"))
    val hideSettingsMenuSupport by toggle(default = false, icon = Vector.lucide("circle-question-mark"))
    val hideSettingsMenuWhatsNew by toggle(default = false, icon = Vector.lucide("newspaper"))
    val hideShopEntry by toggle(default = true, icon = Vector.lucide("shopping-bag"))
    val hideThemeActivityPreviews by toggle(default = true, icon = Vector.lucide("palette"))
    val hideTopServerEmoji by toggle(default = false, icon = Vector.lucide("face-grinning"))
    val hideTypingIndicator by toggle(default = false, icon = Vector.lucide("keyboard-off"))
    val hideUploadMenuApps by toggle(default = false, icon = Vector.lucide("bot"))
    val hideUploadMenuPoll by toggle(default = false, icon = Vector.lucide("chart-column"))
    val hideUploadMenuThread by toggle(default = false, icon = Vector.lucide("messages-square"))
    val instantChatJumps by toggle(default = false, icon = Vector.lucide("chevrons-down"))
    val jumpToFirstMessage by toggle(default = true, icon = Vector.lucide("chevrons-up"))
    val keepDeletedMessages by toggle(default = false, icon = Vector.lucide("message-square-x"))
    val localEditHistory by toggle(default = false, icon = Vector.lucide("rotate-ccw-clock"))
    val localReadState by toggle(default = false, icon = Vector.lucide("check-check"))
    val localThemes by toggle(default = true, icon = Vector.lucide("paintbrush"))
    val markAllServersRead by toggle(default = true, icon = Vector.lucide("mail-check"))
    val messageTranslator by
        choice(
            default = "reseam",
            choices = listOf(
                Choice("reseam", DiscordStrings.messageTranslatorReseam),
                Choice("google", DiscordStrings.messageTranslatorGoogle),
                Choice("ai", DiscordStrings.messageTranslatorAi),
            ),
            icon = Vector.lucide("server"),
        )
    val moderatorBadges by toggle(default = true, icon = Vector.lucide("shield"))
    val phoneMicWithBluetooth by toggle(default = false, icon = Vector.lucide("bluetooth"))
    val plainStickerLinks by toggle(default = false, icon = Vector.lucide("link-2"))
    val preciseTimestamps by toggle(default = false, icon = Vector.lucide("clock"))
    val premiumAppIcons by toggle(default = true, icon = Vector.lucide("shapes"))
    val quickReplyAndDelete by toggle(default = false, icon = Vector.lucide("message-square-reply"))
    val quietSuperReactions by toggle(default = true, icon = Vector.lucide("party-popper"))
    val repliesWithoutPings by toggle(default = false, icon = Vector.lucide("bell-off"))
    val revealSpoilers by toggle(default = false, icon = Vector.lucide("eye"))
    val reviewDb by toggle(default = true, icon = Vector.lucide("message-square-quote"))
    val serverDetails by toggle(default = true, icon = Vector.lucide("info"))
    val showBlockedMessages by toggle(default = false, icon = Vector.lucide("user-x"))
    val skipMaskedLinkWarnings by toggle(default = false, icon = Vector.lucide("external-link"))
    val staticChatEmoji by toggle(default = false, icon = Vector.lucide("circle-pause"))
    val staticChatGifs by toggle(default = false, icon = Vector.lucide("film"))
    val staticProfileDecorations by toggle(default = false, icon = Vector.lucide("circle-user-round"))
    val staticStickers by toggle(default = false, icon = Vector.lucide("sticky-note"))
    val stickerLinks by toggle(default = true, icon = Vector.lucide("sticker"))
    val systemEmoji by toggle(default = false, icon = Vector.lucide("smartphone"))
    val translateMessages by toggle(default = true, icon = Vector.lucide("languages"))
    val uploadOriginalMedia by toggle(default = false, icon = Vector.lucide("image-up"))
}
