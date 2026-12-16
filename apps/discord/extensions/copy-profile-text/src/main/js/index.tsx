// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import type { ReactElement } from "react";
import { Pressable } from "react-native";
import { presentCopiedToClipboard } from "discord:modules/toast/native/ToastUtils.tsx";
import { copy } from "discord:utils/ClipboardUtils.native.tsx";

type View = ReactElement<object> | null;

// Takes the view's own props, so its layout and the links inside it stay as they are.
function copyOnLongPress(view: View, text?: string) {
    if (view === null || !text) return view;
    const onLongPress = () => {
        copy(text);
        presentCopiedToClipboard();
    };
    return <Pressable {...view.props} accessible={false} onLongPress={onLongPress} />;
}

export function Bio(bio: View, props: { displayProfile?: { getPreviewBio(pendingBio?: string): string }; pendingBio?: string }) {
    return copyOnLongPress(bio, props.displayProfile?.getPreviewBio(props.pendingBio));
}

export function UserProfileCustomStatusBubble(bubble: View, props: { customStatusActivity?: { state?: string } }) {
    return copyOnLongPress(bubble, props.customStatusActivity?.state);
}
