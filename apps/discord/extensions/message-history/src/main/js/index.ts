// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { NativeModules } from "react-native";
import ChannelMessages from "discord:lib/ChannelMessages.tsx";
import { resolveHighlightThemedColors } from "discord:modules/messages/native/renderer/RowGeneratorUtils.tsx";

const MAX_MESSAGES = 1000;
const MAX_EDITS = 3;
const MAX_EDIT_LENGTH = 2000;
const DELETED_MARKER = "​";

interface Shown {
    text: string;
    canRecordEdit: boolean;
    editedAt: string | null;
    deleted: boolean;
}

interface Message {
    channel_id: string;
    id: string;
    content: string;
}

// A message as Discord's API sends it, the form the archive keeps so either client can show it again. Only
// messages Discord makes on this phone, such as an upload in progress or a notice, have a state.
type ApiMessage = Message & { state?: string } & Record<string, unknown>;

interface Action {
    type: string;
    channelId?: string;
    message?: ApiMessage;
    messages?: ApiMessage[];
    hasMoreBefore?: boolean;
    hasMoreAfter?: boolean;
}

interface Archive {
    kept: ApiMessage[];
    edits: Record<string, string[]>;
}

const archive = NativeModules.ReseamMessageArchive;
const shownMessages = new Map<string, Shown>();
const apiMessages = new Map<string, ApiMessage>();

let saved: { kept: Map<string, ApiMessage>; edits: Map<string, string[]> } | null = null;

function archived() {
    if (saved == null) {
        const { kept, edits } = JSON.parse(archive.load()) as Archive;
        saved = { kept: new Map(kept.map(message => [message.id, message])), edits: new Map(Object.entries(edits)) };
    }
    return saved;
}

const messageKey = (channelId: string, messageId: string) => `${channelId}:${messageId}`;

// Map order is the eviction order, so a message moves to the end each time it is seen.
function remember<T>(map: Map<string, T>, key: string, value: T) {
    map.delete(key);
    map.set(key, value);
    if (map.size > MAX_MESSAGES) map.delete(map.keys().next().value!);
}

// Only text this phone showed is kept, once per shown version.
function recordShown(message: Message): Shown {
    const key = messageKey(message.channel_id, message.id);
    const shown = shownMessages.get(key) ?? { text: message.content, canRecordEdit: true, editedAt: null, deleted: false };
    remember(shownMessages, key, shown);
    if (shown.text !== message.content) shown.canRecordEdit = true;
    shown.text = message.content;
    return shown;
}

const isLocal = (messageId: string) => apiMessages.get(messageId)?.state !== undefined;

const canKeep = (channelId: string, messageId: string) =>
    !isLocal(messageId) &&
    shownMessages.has(messageKey(channelId, messageId)) &&
    ChannelMessages.getOrCreate(channelId).has(messageId);

function keepDeleted(channelId: string, messageIds: string[]) {
    for (const id of messageIds) {
        shownMessages.get(messageKey(channelId, id))!.deleted = true;
        const message = apiMessages.get(id);
        if (message == null) continue;
        remember(archived().kept, id, message);
        archive.keep(JSON.stringify(message));
    }
    // The row diff compares messages by value, so a kept message must change to be drawn again.
    const messages = messageIds.reduce(
        (all, id) =>
            all.update(id, (message: any) =>
                message.content.endsWith(DELETED_MARKER)
                    ? message
                    : message.set("content", message.content + DELETED_MARKER),
            ),
        ChannelMessages.getOrCreate(channelId),
    );
    ChannelMessages.commit(messages);
}

const isDeleted = (message: Message) =>
    shownMessages.get(messageKey(message.channel_id, message.id))?.deleted === true || archived().kept.has(message.id);

// Snowflakes grow with time and never have leading zeros, so the longer id is the later one.
const compareIds = (a: string, b: string) => a.length - b.length || (a < b ? -1 : a > b ? 1 : 0);

// A load covers its oldest to newest message, or up to the chat's start or end when there is no more.
function withKeptMessages(action: Action) {
    const messages = action.messages!;
    const ids = new Set(messages.map(message => message.id));
    const oldest = messages.reduce<string | null>((min, { id }) => (min == null || compareIds(id, min) < 0 ? id : min), null);
    const newest = messages.reduce<string | null>((max, { id }) => (max == null || compareIds(id, max) > 0 ? id : max), null);
    const covered = (id: string) =>
        (!action.hasMoreBefore || (oldest != null && compareIds(id, oldest) >= 0)) &&
        (!action.hasMoreAfter || (newest != null && compareIds(id, newest) <= 0));
    const missing = [...archived().kept.values()].filter(
        message => message.channel_id === action.channelId && !ids.has(message.id) && covered(message.id),
    );
    if (missing.length > 0) action.messages = [...messages, ...missing].sort((a, b) => compareIds(b.id, a.id));
}

// Old versions go above the text, so Discord's (edited) mark stays beside the text it marks.
const quoted = (text: string) => text.split("\n").map(line => `> -# ${line}`).join("\n");

const displayText = (content: string, edits: string[]) =>
    [...edits.map(quoted), content.endsWith(DELETED_MARKER) ? content.slice(0, -DELETED_MARKER.length) : content]
        .filter(part => part !== "")
        .join("\n");

export function withHistory(args: any) {
    if (args.isInlineReplyPreview) return args;
    const shown = recordShown(args.message);
    const edits = archived().edits.get(args.message.id) ?? [];
    if (args.isEditing || (!shown.deleted && edits.length === 0)) return args;
    return { ...args, message: args.message.set("content", displayText(args.message.content, edits)) };
}

export function deletedHighlight(args: { message: Message; theme: unknown; isEditing: boolean }, highlight: unknown) {
    if (args.isEditing || !isDeleted(args.message)) return highlight;
    const colors = resolveHighlightThemedColors(args.theme);
    return { backgroundColor: colors.automodBlockedBackgroundColor, gutterColor: colors.automodBlockedGutterColor };
}

export function onDispatch(action: Action) {
    switch (action.type) {
        case "MESSAGE_CREATE":
            remember(apiMessages, action.message!.id, { ...action.message! });
            break;
        case "MESSAGE_UPDATE": {
            const known = apiMessages.get(action.message!.id);
            if (known != null) Object.assign(known, action.message);
            break;
        }
        case "LOAD_MESSAGES_SUCCESS":
            for (const message of action.messages!) remember(apiMessages, message.id, { ...message });
            withKeptMessages(action);
            break;
        // What was kept belongs to the account that saw it.
        case "LOGOUT":
            shownMessages.clear();
            apiMessages.clear();
            saved = { kept: new Map(), edits: new Map() };
            archive.clear();
            break;
    }
}

// True when the message stays, marked deleted; Flux then redraws its row.
export function keepDeletedMessage(action: { local?: boolean; channelId: string; id: string }) {
    if (action.local === true || !canKeep(action.channelId, action.id)) return false;
    keepDeleted(action.channelId, [action.id]);
    return true;
}

let keptInBulkDelete = false;

export function withoutKeptMessages(action: { local?: boolean; channelId: string; ids: string[] }) {
    const kept = action.local === true ? [] : action.ids.filter(id => canKeep(action.channelId, id));
    keptInBulkDelete = kept.length > 0;
    if (!keptInBulkDelete) return action;
    keepDeleted(action.channelId, kept);
    return { ...action, ids: action.ids.filter(id => !kept.includes(id)) };
}

// Kept messages changed the store even when Discord removed nothing.
export function bulkDeleteResult(changed: unknown) {
    return keptInBulkDelete || changed;
}

export function recordEdit(message: Message, update: any, updated: Message) {
    const shown = shownMessages.get(messageKey(message.channel_id, message.id));
    const isTextEdit =
        update.edited_timestamp != null && typeof update.content === "string" && updated.content !== message.content;
    // A bot's reply has no text until the bot has thought of it.
    if (shown?.canRecordEdit && shown.text !== "" && isTextEdit && String(update.edited_timestamp) !== shown.editedAt) {
        shown.editedAt = String(update.edited_timestamp);
        shown.canRecordEdit = false;
        const edits = [...(archived().edits.get(message.id) ?? []), shown.text.slice(0, MAX_EDIT_LENGTH)].slice(-MAX_EDITS);
        remember(archived().edits, message.id, edits);
        archive.setEdits(message.id, edits);
    }
}
