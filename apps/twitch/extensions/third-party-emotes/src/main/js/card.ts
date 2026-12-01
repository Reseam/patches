// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { type ReactNode, cloneElement, createElement, isValidElement } from "react";
import { Image, View } from "react-native";
import { CoreText } from "twitch:design/CoreText";
import { type Emote, emotesById, kindLabel, providerOf } from "./emotes";

// Twitch's emote card draws its emote this tall.
const IMAGE_SIZE = 56;
// A wider emote shrinks, so the name keeps room next to it.
const MAX_RATIO = 3;

// JavaScript hooks cannot read Reseam's string tables, so the card's labels stay English.
const ALIAS_LABEL = "Alias of";
const OWNER_LABEL = "By";

const styles = {
    card: { flexDirection: "row", alignItems: "center", gap: 16, padding: 16 },
    text: { flexGrow: 1, flexShrink: 1, minWidth: 0, gap: 2 },
} as const;

type HostProps = { emoteID?: string | null; token?: string | null };

const caption = (text: string) => createElement(CoreText, { type: "caption", color: "alt-2" }, text);

function EmoteCard({ emote, name }: { emote: Emote; name: string }) {
    const image = {
        width: IMAGE_SIZE * Math.min(emote.aspectRatio, MAX_RATIO),
        height: IMAGE_SIZE,
    };
    return createElement(
        View,
        { style: styles.card, testID: "reseam-third-party-emote-card" },
        createElement(Image, { source: { uri: emote.url }, resizeMode: "contain", style: image }),
        createElement(
            View,
            { style: styles.text },
            createElement(CoreText, { bold: true, numberOfLines: 1 }, name),
            caption(kindLabel(providerOf(emote), emote.channelEmote)),
            emote.original == null ? null : caption(`${ALIAS_LABEL} ${emote.original}`),
            emote.owner == null ? null : caption(`${OWNER_LABEL} ${emote.owner}`),
        ),
    );
}

// EmoteCardHost memoizes its element.
const cards = new WeakMap<object, unknown>();

/**
 * Shows a third-party emote's name, provider and owner in Twitch's emote card sheet, which otherwise asks Twitch about
 * an emote it doesn't know.
 */
export function withThirdPartyCard(element: unknown, props: HostProps | null | undefined) {
    const emote = props?.emoteID == null ? undefined : emotesById.get(props.emoteID);
    if (emote === undefined || !isValidElement<{ children?: unknown }>(element)) return element;
    let copy = cards.get(element);
    if (copy === undefined) {
        // EmoteCardHost returns its bottom sheet, then the report flow.
        const [sheet, ...rest] = Array.isArray(element.props.children) ? element.props.children : [];
        const card = createElement(EmoteCard, { emote, name: props?.token || emote.code });
        copy = isValidElement(sheet) ? cloneElement(element, {}, cloneElement(sheet, {}, card), ...(rest as ReactNode[])) : element;
        cards.set(element, copy);
    }
    return copy;
}
