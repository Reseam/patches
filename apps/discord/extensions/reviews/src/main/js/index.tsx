// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import type { ReactNode } from "react";
import { NativeModules } from "react-native";
import { ChatDotsIcon } from "discord:design/components/Icon/native/redesign/generated/ChatDotsIcon.tsx";
import { ActionSheetRow } from "discord:design/native.tsx";
import ActionSheets from "discord:modules/action_sheet/native/ActionSheetActionCreators.tsx";
import { authorize } from "discord:modules/oauth2/actions.tsx";
import UserStore from "discord:stores/UserStore.tsx";

interface Author {
    id: string;
    username: string;
    globalName?: string | null;
}

interface Row {
    icon: ReactNode;
    label: string;
    onPress(): void;
}

interface AuthorizationRequest {
    clientId: string;
    scope: string;
    redirectUri: string;
}

const reviews = NativeModules.ReseamReviews;
let answeringSignIns = false;

// The reviews screen asks for consent before requesting a sign-in, so this authorizes without Discord's prompt.
async function answerSignIns() {
    for (;;) {
        const request = (await reviews.nextAuthorization()) as AuthorizationRequest;
        try {
            const { location } = await authorize({
                authorize: true,
                clientId: request.clientId,
                scopes: [request.scope],
                responseType: "code",
                redirectUri: request.redirectUri,
                permissions: BigInt(0),
            });
            reviews.authorized(location);
        } catch (error: any) {
            reviews.authorizationFailed(String(error?.body?.message ?? error?.message ?? error));
        }
    }
}

function open(author: Author) {
    if (!answeringSignIns) {
        answeringSignIns = true;
        answerSignIns();
    }
    reviews.open(author.id, author.globalName ?? author.username, UserStore.getCurrentUser().id);
}

export function render(groups: Row[][] | null, sheet: { message: { author: Author } } | null) {
    if (sheet === null || groups === null) return groups;
    const { author } = sheet.message;
    const row: Row = {
        icon: <ActionSheetRow.Icon IconComponent={ChatDotsIcon} />,
        label: reviews.menuLabel(),
        onPress: () => {
            ActionSheets.hideActionSheet();
            open(author);
        },
    };
    return [...groups, [row]];
}
