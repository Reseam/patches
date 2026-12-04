// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { cloneElement, createElement, isValidElement } from "react";
import { CoreText } from "twitch:design/CoreText";
import { PROVIDERS, type Provider, appended, kindLabel, perChannel, providerOf } from "./emotes";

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

// Each provider's channel emotes, then its global ones. Nothing draws the tray again when the providers answer, so a
// picker that opened before they answered shows their emotes the next time it opens.
const sectionsOf = perChannel((emotes, channel) =>
    PROVIDERS.flatMap(provider =>
        [true, false].flatMap(channelEmotes => {
            const shown = emotes.list.filter(emote => emote.channelEmote === channelEmotes && providerOf(emote) === provider);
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
    ),
);

/** Adds the third-party emote sections after Twitch's sections of the emote picker. */
export function withThirdPartySections(props: TrayProps | null | undefined) {
    const sections = props?.sections;
    const channel = props?.channelID;
    if (props == null || !Array.isArray(sections) || !channel) return props;
    const extra = sectionsOf(channel);
    return extra.length === 0 ? props : { ...props, sections: appended(sections, extra) };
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
