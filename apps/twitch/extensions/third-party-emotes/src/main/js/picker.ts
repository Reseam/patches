// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { cloneElement, createElement, isValidElement } from "react";
import { CoreText } from "twitch:design/CoreText";
import { PROVIDERS, type Provider, emotesOf, kindLabel, providerOf } from "./emotes";

type Section = { id?: string; category?: string };
type TrayProps = { sections?: readonly Section[] | null; channelID?: string | null };
type NavCategory = { key?: string; context?: string; label?: string };
type TabProps = { category?: NavCategory | null; active?: boolean };

// Twitch's own categories come from EMOTE_PICKER_CONTEXT, which has no reseam_ names.
const categoryOf = (provider: Provider) => `reseam_${provider}`;

const typeOf = (provider: Provider, channelEmote: boolean) => `reseam_${provider}_${channelEmote ? "channel" : "global"}`;

/** Names an emote picker section the way Twitch does, such as `7TV Global Emotes`. */
const sectionTitle = (provider: Provider, channelEmotes: boolean) => `${kindLabel(provider, channelEmotes)}s`;

// An emote picker tab is 36 dp wide, so its label is a short provider name.
const TAB_LABELS = new Map<string, string>([
    [categoryOf("7tv"), "7TV"],
    [categoryOf("bttv"), "BTTV"],
    [categoryOf("ffz"), "FFZ"],
]);

const TYPE_LABELS = new Map<string, string>(
    PROVIDERS.flatMap(provider => [true, false].map(channelEmote => [typeOf(provider, channelEmote), kindLabel(provider, channelEmote)] as const)),
);

// A channel's emotes stay the same while the app runs, so the extension builds each channel's sections once.
const sectionsByChannel = new Map<string, readonly object[]>();

/** The picker sections of [channel]'s third-party emotes: each provider's channel emotes, then its global ones. */
function thirdPartySections(channel: string): readonly object[] {
    const built = sectionsByChannel.get(channel);
    if (built !== undefined) return built;
    // Nothing draws the tray again when the providers answer. A picker that opened before they answered shows their
    // emotes the next time it opens.
    const emotes = emotesOf(channel)?.list;
    if (emotes === undefined) return [];
    const sections = PROVIDERS.flatMap(provider =>
        [true, false].flatMap(channelEmotes => {
            const shown = emotes.filter(emote => emote.channelEmote === channelEmotes && providerOf(emote) === provider);
            if (shown.length === 0) return [];
            const id = `reseam-${provider}-${channelEmotes ? channel : "global"}`;
            const category = categoryOf(provider);
            const type = typeOf(provider, channelEmotes);
            return [{
                id,
                category,
                title: sectionTitle(provider, channelEmotes),
                emotes: shown.map(emote => ({ id: emote.id, token: emote.code, setID: id, type, context: category })),
                avatarURL: null,
                ownerLogin: null,
            }];
        }),
    );
    sectionsByChannel.set(channel, sections);
    return sections;
}

// The tray memoizes its grid and tabs by the sections list.
const sectionCopies = new WeakMap<object, { added: readonly object[]; sections: readonly object[] }>();

/** Adds the third-party emote sections after Twitch's sections of the emote picker. */
export function withThirdPartySections(props: TrayProps | null | undefined) {
    const sections = props?.sections;
    const channel = props?.channelID;
    if (props == null || !Array.isArray(sections) || !channel) return props;
    const extra = thirdPartySections(channel);
    if (extra.length === 0) return props;
    let copy = sectionCopies.get(sections);
    if (copy?.added !== extra) {
        copy = { added: extra, sections: [...sections, ...extra] };
        sectionCopies.set(sections, copy);
    }
    return { ...props, sections: copy.sections };
}

/** Adds a tab for each provider to the emote picker. Each tab jumps to its provider's first section. */
export function withThirdPartyTabs(categories: readonly NavCategory[] | null | undefined, sections: readonly Section[] | null | undefined) {
    if (!Array.isArray(categories) || !Array.isArray(sections)) return categories;
    const tabs: NavCategory[] = [];
    for (const section of sections) {
        const label = section.category === undefined ? undefined : TAB_LABELS.get(section.category);
        if (label !== undefined && !tabs.some(tab => tab.context === section.category)) {
            tabs.push({ key: section.id, context: section.category, label });
        }
    }
    return tabs.length === 0 ? categories : [...categories, ...tabs];
}

// NavTabComponent memoizes its element, and draws no icon for a category it doesn't know.
const labeledTabs = new WeakMap<object, unknown>();

/** Writes the provider's short name in a third-party tab, in Twitch's tab colors. */
export function withProviderLabel(element: unknown, props: TabProps | null | undefined) {
    const context = props?.category?.context;
    const label = context === undefined ? undefined : TAB_LABELS.get(context);
    if (label === undefined || !isValidElement<{ children?: unknown }>(element)) return element;
    let copy = labeledTabs.get(element);
    if (copy === undefined) {
        const glyph = element.props.children;
        const text = createElement(
            CoreText,
            {
                type: "caption",
                bold: true,
                numberOfLines: 1,
                adjustsFontSizeToFit: true,
                colorOverride: props?.active ? "textLink" : "textBase",
            },
            label,
        );
        copy = isValidElement(glyph) ? cloneElement(element, {}, cloneElement(glyph, {}, text)) : element;
        labeledTabs.set(element, copy);
    }
    return copy;
}

/** Names a third-party emote's kind under the emote picker's preview. */
export function withThirdPartyTypeLabel(label: unknown, type: unknown) {
    return (typeof type === "string" && TYPE_LABELS.get(type)) || label;
}
