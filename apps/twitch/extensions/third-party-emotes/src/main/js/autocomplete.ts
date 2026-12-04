// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { emotesOf } from "./emotes";

type ComposerProps = { emoteSuggestions?: readonly object[] | null; channelID?: string | null };

// A channel's emotes stay the same while the app runs.
const suggestionsByChannel = new Map<string, readonly object[]>();

// byCode holds the emote that chat draws for each code, so each code gets one suggestion.
function thirdPartySuggestions(channel: string): readonly object[] {
    const built = suggestionsByChannel.get(channel);
    if (built !== undefined) return built;
    const emotes = emotesOf(channel)?.byCode;
    if (emotes === undefined) return [];
    const suggestions = Array.from(emotes.values(), emote => ({ id: emote.id, token: emote.code }));
    suggestionsByChannel.set(channel, suggestions);
    return suggestions;
}

// useChatComposer memoizes its emote provider by the suggestions list.
const suggestionCopies = new WeakMap<object, { added: readonly object[]; suggestions: readonly object[] }>();

/** Adds the third-party emotes after Twitch's emotes in the chat input's autocomplete. */
export function withThirdPartySuggestions(props: ComposerProps | null | undefined) {
    const suggestions = props?.emoteSuggestions;
    const channel = props?.channelID;
    if (props == null || !Array.isArray(suggestions) || !channel) return props;
    const extra = thirdPartySuggestions(channel);
    if (extra.length === 0) return props;
    let copy = suggestionCopies.get(suggestions);
    if (copy?.added !== extra) {
        copy = { added: extra, suggestions: [...suggestions, ...extra] };
        suggestionCopies.set(suggestions, copy);
    }
    return { ...props, emoteSuggestions: copy.suggestions };
}
