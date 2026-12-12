// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { type ReactNode, useEffect } from "react";
import { NativeModules } from "react-native";
import { LanguageIcon } from "discord:design/components/Icon/native/redesign/generated/LanguageIcon.tsx";
import { ActionSheetRow } from "discord:design/native.tsx";
import ActionSheets from "discord:modules/action_sheet/native/ActionSheetActionCreators.tsx";

interface Message {
    id: string;
    channel_id: string;
    content: string;
    set(key: "content", value: string): Message;
}

interface Shown {
    label: string;
    text: string | null;
    pending: boolean;
}

interface RowManager {
    updateRows(options: { updateMessageIds?: Set<string>; forceRender?: boolean }): void;
}

interface Row {
    icon: ReactNode;
    label: string;
    onPress(): void;
}

const translations = NativeModules.ReseamTranslate;

// Each open chat's own row manager redraws the rows a translation changes.
const rowManagers = new Map<string, RowManager>();
const awaited = new Set<string>();

export function useRowManager(options: { channel: { id: string } }, rowManager: RowManager) {
    const channelId = options.channel.id;
    useEffect(() => {
        rowManagers.set(channelId, rowManager);
        return () => {
            if (rowManagers.get(channelId) === rowManager) rowManagers.delete(channelId);
        };
    }, [channelId, rowManager]);
}

function redraw(channelId: string, messageIds?: string[]) {
    rowManagers.get(channelId)?.updateRows(messageIds === undefined ? { forceRender: true } : { updateMessageIds: new Set(messageIds) });
}

const quote = (text: string) => text.split("\n").map(line => `> ${line}`).join("\n");

export function createMessageContent<Args extends { message: Message; isEditing?: boolean; isInlineReplyPreview?: boolean }>(args: Args): Args {
    if (args.isEditing || args.isInlineReplyPreview) return args;
    const { message } = args;
    const shown = translations.shown(message.channel_id, message.id, message.content) as Shown | null;
    if (shown === null) return args;
    if (shown.pending && !awaited.has(message.id)) {
        awaited.add(message.id);
        translations.whenTranslated(message.id).then(() => {
            awaited.delete(message.id);
            redraw(message.channel_id, [message.id]);
        });
    }
    const translation = shown.text === null ? "" : `\n${quote(shown.text)}`;
    return { ...args, message: message.set("content", `${message.content}\n-# ${shown.label}${translation}`) };
}

export function render(groups: Row[][] | null, sheet: { message: Message; channel: { id: string } } | null) {
    if (sheet === null || groups === null) return groups;
    const { message, channel } = sheet;
    const labels = translations.menuLabels(channel.id, message.id, message.content) as { message: string | null; chat: string };
    const row = (label: string, toggle: () => void): Row => ({
        icon: <ActionSheetRow.Icon IconComponent={LanguageIcon} />,
        label,
        onPress: () => {
            ActionSheets.hideActionSheet();
            toggle();
        },
    });
    const rows = [
        ...(labels.message === null
            ? []
            : [
                  row(labels.message, () => {
                      translations.toggleMessage(channel.id, message.id);
                      redraw(channel.id, [message.id]);
                  }),
              ]),
        row(labels.chat, () => {
            translations.toggleChat(channel.id);
            redraw(channel.id);
        }),
    ];
    return [...groups, rows];
}
