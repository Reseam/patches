// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { NativeModules } from "react-native";

// Chat messages, first-time chats, channel point rewards and notices with a message, such as resubs, keep the user's
// text in body.
type LineProps = { line?: { body?: unknown } | null };

let lowercaseKeywords: string[] | undefined;

// Chat renders a line many times, so the extension remembers whether each line matched a keyword.
const verdicts = new WeakMap<object, boolean>();

/** Returns the hidden keywords in lowercase. It reads them once, so a change to them applies after a restart. */
function hiddenKeywords(): string[] {
    lowercaseKeywords ??= (NativeModules.ReseamTwitchChatKeywords?.hiddenKeywords() ?? "")
        .split("\n")
        .map(keyword => keyword.trim().toLowerCase())
        .filter(keyword => keyword !== "");
    return lowercaseKeywords;
}

export function hasHiddenKeyword(props: LineProps | null | undefined) {
    const line = props?.line;
    const keywords = hiddenKeywords();
    if (line == null || typeof line.body !== "string" || keywords.length === 0) return false;
    let hidden = verdicts.get(line);
    if (hidden === undefined) {
        const body = line.body.toLowerCase();
        hidden = keywords.some(keyword => body.includes(keyword));
        verdicts.set(line, hidden);
    }
    return hidden;
}
