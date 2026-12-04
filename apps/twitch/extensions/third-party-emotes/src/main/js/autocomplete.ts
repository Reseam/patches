// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { appended, perChannel } from "./emotes";

type ComposerProps = { emoteSuggestions?: readonly object[] | null; channelID?: string | null };

// byCode holds the emote that chat draws for each code, so each code gets one suggestion.
const suggestionsOf = perChannel(emotes => Array.from(emotes.byCode.values(), emote => ({ id: emote.id, token: emote.code })));

/** Adds the third-party emotes after Twitch's emotes in the chat input's autocomplete. */
export function withThirdPartySuggestions(props: ComposerProps | null | undefined) {
    const suggestions = props?.emoteSuggestions;
    const channel = props?.channelID;
    if (props == null || !Array.isArray(suggestions) || !channel) return props;
    const extra = suggestionsOf(channel);
    return extra.length === 0 ? props : { ...props, emoteSuggestions: appended(suggestions, extra) };
}
