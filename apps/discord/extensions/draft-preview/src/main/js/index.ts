// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { cloneElement, type ReactElement } from "react";
import MessageActions from "discord:actions/MessageActionCreators.tsx";
import { MessageFlags, MessageStates } from "discord:Constants.tsx";
import createMessage from "discord:modules/messages/createMessage.tsx";
import DraftStore, { DraftType } from "discord:stores/DraftStore.tsx";

const HOLD_MS = 2000;

// Shows the draft as an ephemeral message from the current user, which only this phone has and
// Discord lets the user dismiss.
function showPreview(channelId: string): boolean {
    const content: string = DraftStore.getDraft(channelId, DraftType.ChannelMessage);
    if (content.trim() === "") return false;
    MessageActions.receiveMessage(
        channelId,
        createMessage({ channelId, content, flags: MessageFlags.EPHEMERAL, state: MessageStates.SENT }),
    );
    return true;
}

// Discord's action button drops props it does not know; the long press reaches its pressable.
export function withLongPress(pressable: ReactElement<any> | null, props: { onLongPress?: (event: unknown) => void }) {
    return pressable && props.onLongPress ? cloneElement(pressable, { onLongPress: props.onLongPress, delayLongPress: HOLD_MS }) : pressable;
}

// The send button is the action button its renderer gives `onSendMessage` as `onPress`.
function withPreview(sendButton: ReactElement<any> | null, onSendMessage: (event: unknown) => void, channelId: string) {
    const button = sendButton?.props.children;
    if (sendButton == null || button?.props.onPress !== onSendMessage) return sendButton;
    // Files alone have no text to preview, and a long press takes the press that would send them.
    const onLongPress = (event: unknown) => {
        if (!showPreview(channelId)) onSendMessage(event);
    };
    return cloneElement(sendButton, {}, cloneElement(button, { onLongPress }));
}

export function sendButtonWithPreview(
    sendButton: ReactElement<any> | null,
    props: { onSendMessage: (event: unknown) => void; channel: { id: string } },
) {
    return withPreview(sendButton, props.onSendMessage, props.channel.id);
}

export function sendButtonItemWithPreview(
    sendButton: ReactElement<any> | null,
    props: { onSendMessage: (event: unknown) => void; channelId: string },
) {
    return withPreview(sendButton, props.onSendMessage, props.channelId);
}
