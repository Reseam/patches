// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { NativeModules } from "react-native";

export type Emote = {
    code: string;
    /**
     * The provider's name and its id for the emote, such as `7tv:01F6MZGCNG000255K4X1K96L0Y`, then the channel's id for
     * an emote of the channel's own set.
     */
    id: string;
    url: string;
    aspectRatio: number;
    /** Whether the emote comes from the channel's own emote set rather than the provider's global set. */
    channelEmote: boolean;
    owner?: string;
    /** The emote's own name, when the channel's emote set renamed it. */
    original?: string;
};

export const PROVIDERS = ["7tv", "bttv", "ffz"] as const;

export type Provider = (typeof PROVIDERS)[number];

type ChannelEmotes = { byCode: ReadonlyMap<string, Emote>; list: readonly Emote[] };

type ProviderLabels = { channelEmote: string; globalEmote: string; channelEmotes: string; globalEmotes: string };

const emotesByChannel = new Map<string, ChannelEmotes>();

export const emotesById = new Map<string, Emote>();

/** The third-party emotes of [channelId], or undefined until each enabled provider has answered. */
export function emotesOf(channelId: string) {
    let emotes = emotesByChannel.get(channelId);
    if (emotes === undefined) {
        const json = NativeModules.ReseamTwitchEmotes.emotes(channelId);
        if (json == null) return undefined;
        const list = JSON.parse(json) as Emote[];
        // Later emotes override earlier ones with the same code.
        const byCode = new Map<string, Emote>();
        for (const emote of list) {
            // Channels can add the same emote under other names, so a channel emote's id ends with the channel's id.
            if (emote.channelEmote) emote.id = `${emote.id}:${channelId}`;
            byCode.set(emote.code, emote);
            emotesById.set(emote.id, emote);
        }
        emotes = { byCode, list };
        emotesByChannel.set(channelId, emotes);
    }
    return emotes;
}

export const providerOf = (emote: Emote) => emote.id.slice(0, emote.id.indexOf(":")) as Provider;

let labels: Record<Provider, ProviderLabels> | undefined;

const labelsOf = (provider: Provider) => (labels ??= JSON.parse(NativeModules.ReseamTwitchEmotes.labels()))[provider];

/** Names an emote's kind the way Twitch's emote card does, such as `7TV Channel Emote`. */
export const kindLabel = (provider: Provider, channelEmote: boolean) =>
    channelEmote ? labelsOf(provider).channelEmote : labelsOf(provider).globalEmote;

/** Names an emote picker section the way Twitch does, such as `7TV Global Emotes`. */
export const sectionTitle = (provider: Provider, channelEmotes: boolean) =>
    channelEmotes ? labelsOf(provider).channelEmotes : labelsOf(provider).globalEmotes;

export const aliasLabel = (original: string): string => NativeModules.ReseamTwitchEmotes.aliasOf(original);

export const ownerLabel = (owner: string): string => NativeModules.ReseamTwitchEmotes.ownedBy(owner);

/**
 * Builds a list from each channel's emotes once, since they stay the same while the app runs. Until the channel's
 * emotes are known it returns an empty list and builds nothing.
 */
export function perChannel<T>(build: (emotes: ChannelEmotes, channel: string) => readonly T[]) {
    const built = new Map<string, readonly T[]>();
    return (channel: string): readonly T[] => {
        const cached = built.get(channel);
        if (cached !== undefined) return cached;
        const emotes = emotesOf(channel);
        if (emotes === undefined) return [];
        const list = build(emotes, channel);
        built.set(channel, list);
        return list;
    };
}

// Twitch memoizes the emote picker's grid and the composer's emote provider by the list it is given.
const appendedCopies = new WeakMap<object, { added: readonly object[]; list: readonly object[] }>();

/** [list] followed by [added], the same array each time for the same two. */
export function appended(list: readonly object[], added: readonly object[]): readonly object[] {
    let copy = appendedCopies.get(list);
    if (copy?.added !== added) {
        copy = { added, list: [...list, ...added] };
        appendedCopies.set(list, copy);
    }
    return copy.list;
}
