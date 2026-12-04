// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { type ReactNode, cloneElement, isValidElement } from "react";
import { type StyleProp, StyleSheet, type ViewStyle } from "react-native";
import { type Emote, PROVIDERS, emotesById, emotesOf } from "./emotes";

export { withThirdPartySuggestions } from "./autocomplete";
export { withThirdPartyCard } from "./card";
export { withProviderLabel, withThirdPartySections, withThirdPartyTabs, withThirdPartyTypeLabel } from "./picker";

type EmotePosition = { id: string; start: number; end: number };
type ChatMessage = { body?: string | null; emotes?: readonly EmotePosition[] | null; sourceRoomID?: string | null };
type RowProps = { message?: ChatMessage | null; channelID?: string | null };
type EmotePartProps = { emoteId?: string | null };
type PartNodeProps = { src?: string; style?: StyleProp<ViewStyle>; children?: ReactNode };

// makeEmoteURL builds this address from an emote id, a format, a theme and a scale.
const TWITCH_EMOTE_URL = "https://static-cdn.jtvnw.net/emoticons/v2/";

const messageCopies = new WeakMap<ChatMessage, ChatMessage>();

// Twitch counts emote positions in code points, with an inclusive end.
function withEmotes(message: ChatMessage, body: string, emotes: ReadonlyMap<string, Emote>): ChatMessage {
    const twitchEmotes = message.emotes ?? [];
    const added: EmotePosition[] = [];
    const characters = Array.from(body);
    let start = 0;
    for (let index = 0; index <= characters.length; index++) {
        const character = characters[index];
        if (character !== undefined && !/\s/.test(character)) continue;
        const end = index - 1;
        const emote = end >= start ? emotes.get(characters.slice(start, index).join("")) : undefined;
        if (emote !== undefined && !twitchEmotes.some(it => it.start <= end && it.end >= start)) added.push({ id: emote.id, start, end });
        start = index + 1;
    }
    return added.length === 0 ? message : { ...message, emotes: [...twitchEmotes, ...added] };
}

/** Marks the 7TV, BetterTTV and FrankerFaceZ emotes in a chat row's message, once the channel's emotes are known. */
export function withThirdPartyEmotes(props: RowProps | null | undefined) {
    const message = props?.message;
    const body = message?.body;
    const channelId = message?.sourceRoomID || props?.channelID;
    if (props == null || message == null || !body || !channelId) return props;
    let copy = messageCopies.get(message);
    if (copy === undefined) {
        const emotes = emotesOf(channelId);
        if (emotes === undefined) return props;
        copy = withEmotes(message, body, emotes.byCode);
        messageCopies.set(message, copy);
    }
    return copy === message ? props : { ...props, message: copy };
}

// EmotePart draws the image inside a pressable text. Pressing it opens the emote card, which withThirdPartyCard fills in.
function drawn(node: ReactNode, emote: Emote): ReactNode {
    if (!isValidElement<PartNodeProps>(node)) return node;
    const { src, style, children } = node.props;
    const height = StyleSheet.flatten(style)?.height;
    const sized = typeof height === "number" ? [style, { width: height * emote.aspectRatio }] : style;
    return src === undefined ? cloneElement(node, { style: sized }, drawn(children, emote)) : cloneElement(node, { src: emote.url, style: sized });
}

/** Draws [part], the emote part Twitch drew for [props], with the third-party emote that [props] name. */
export function thirdPartyEmotePart(props: EmotePartProps | null | undefined, part: ReactNode) {
    const emote = props?.emoteId == null ? undefined : emotesById.get(props.emoteId);
    return emote === undefined ? part : drawn(part, emote);
}

/** Returns the image address of the third-party emote that [url] names, or [url] itself for any other address. */
export function withThirdPartyUrl(url: unknown) {
    if (typeof url !== "string" || !url.startsWith(TWITCH_EMOTE_URL)) return url;
    const start = TWITCH_EMOTE_URL.length;
    // This runs for every address that makeEmoteURL builds, so it returns here for a Twitch emote before any other work.
    if (!PROVIDERS.some(provider => url.startsWith(provider, start))) return url;
    const end = url.indexOf("/", start);
    const segment = url.slice(start, end === -1 ? undefined : end);
    // makeEmoteURL may percent-encode the colons of a third-party id.
    return emotesById.get(segment.includes("%") ? decodeURIComponent(segment) : segment)?.url ?? url;
}
