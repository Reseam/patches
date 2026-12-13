// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import type { ReactNode } from "react";
import { NativeModules } from "react-native";
import { ChatDotsIcon } from "discord:design/components/Icon/native/redesign/generated/ChatDotsIcon.tsx";
import { TableRow } from "discord:design/native.tsx";
import { authorize } from "discord:modules/oauth2/actions.tsx";
import UserStore from "discord:stores/UserStore.tsx";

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

function open(userId: string) {
    if (!answeringSignIns) {
        answeringSignIns = true;
        answerSignIns();
    }
    const user = UserStore.getUser(userId);
    reviews.open(userId, user.globalName ?? user.username, UserStore.getCurrentUser().id);
}

// The profile's Note card, followed by the user's reviews.
export function withReviews(note: ReactNode, props: { userId: string }) {
    return (
        <>
            {note}
            <TableRow
                label={reviews.menuLabel()}
                icon={<TableRow.Icon IconComponent={ChatDotsIcon} />}
                arrow
                start
                end
                onPress={() => open(props.userId)}
            />
        </>
    );
}
