// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

interface Embed {
    type?: string;
    url?: string;
    provider?: object;
    video?: object;
}

const EMOJI_OR_STICKER = /^https:\/\/(cdn|media)\.discordapp\.(com|net)\/(emojis|stickers)\//;

// The types Discord gives the cards it makes from links. Its other types belong to system messages.
const LINK_TYPES = ["article", "audio", "components", "gifv", "image", "link", "post_preview", "tweet", "video"];

// A rich embed is a bot's own or, for some sites, Discord's card. People can't send embeds, and bots can't
// set a provider or a video.
function isLinkCard({ type = "", url = "", provider, video }: Embed, byPerson: boolean) {
    if (EMOJI_OR_STICKER.test(url)) return false;
    return LINK_TYPES.includes(type) || (type === "rich" && (byPerson || provider != null || video != null));
}

function withoutCards(message: any, byPerson: boolean) {
    const kept = message.embeds.filter((embed: Embed) => !isLinkCard(embed, byPerson));
    return kept.length === message.embeds.length ? message : message.set("embeds", kept);
}

export function withoutLinkCards(args: any) {
    const message = withoutCards(args.message, !args.message.author.bot && args.message.webhookId == null);
    if (message.messageSnapshots.length === 0) return { ...args, message };
    // A forward doesn't say who wrote it.
    const snapshots = message.messageSnapshots.map((snapshot: any) =>
        snapshot.set("message", withoutCards(snapshot.message, false)),
    );
    return { ...args, message: message.set("messageSnapshots", snapshots) };
}
