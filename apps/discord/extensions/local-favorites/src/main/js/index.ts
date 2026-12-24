// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { NativeModules } from "react-native";
import { HTTP } from "discord:../discord_common/js/packages/http-utils/HTTPUtils.tsx";
import { PreloadedUserSettings } from "discord:../discord_common/js/packages/protos/discord_protos/discord_users/v1/preloaded_user_settings.tsx";
import { MAX_FAVORITE_CHANNELS } from "discord:modules/favorites/FavoritesConstants.tsx";
import { PreloadedUserSettingsActionCreators } from "discord:modules/user_settings/UserSettingsProtoActionCreators.tsx";
import { b64ToPreloadedUserSettingsProto, protoToB64 } from "discord:modules/user_settings/UserSettingsUtils.tsx";
import AuthenticationStore from "discord:stores/AuthenticationStore.tsx";

const PRELOADED_SETTINGS = 1;

interface Settings {
    favorites?: { favoriteChannels: Record<string, unknown> };
}

interface SettingsUpdate {
    settings: { type: number; proto: Settings };
    partial?: boolean;
    local?: boolean;
}

const favorites = NativeModules.ReseamLocalFavorites;

const encoded = (settings: Settings): string =>
    protoToB64(PreloadedUserSettings, PreloadedUserSettings.create({ favorites: settings.favorites }));

const decoded = (settings: string): Settings["favorites"] => b64ToPreloadedUserSettingsProto(settings).favorites;

const withLocal = (user: string, settings: Settings): Settings => ({
    ...settings,
    favorites: decoded(favorites.received(user, encoded(settings))),
});

export function onLogin(action: { user: { id: string }; userSettingsProto?: Settings | null }) {
    const callbacks = PreloadedUserSettingsActionCreators.beforeSendCallbacks;
    if (!callbacks.includes(withoutLocal)) callbacks.push(withoutLocal);
    const user = action.user.id;
    if (action.userSettingsProto != null) action.userSettingsProto = withLocal(user, action.userSettingsProto);
    // Discord leaves the settings out while its app has them saved.
    else if (!favorites.isKnown(user)) {
        HTTP.get({ url: `/users/@me/settings-proto/${PRELOADED_SETTINGS}`, rejectWithError: false })
            .then(({ body }: { body: { settings: string } }) => favorites.learn(user, body.settings));
    }
}

export function onSettingsUpdate({ settings, partial, local }: SettingsUpdate) {
    if (settings.type !== PRELOADED_SETTINGS || (partial && settings.proto.favorites == null)) return;
    const user = AuthenticationStore.getId();
    if (local) {
        if (settings.proto.favorites != null) favorites.edited(user, encoded(settings.proto));
    } else settings.proto = withLocal(user, settings.proto);
}

const withoutLocal = {
    hasChanges: () => false,
    processProto(settings: Settings) {
        if (settings.favorites != null) settings.favorites = decoded(favorites.saved(AuthenticationStore.getId(), encoded(settings)));
    },
};

export const favoritesLimits = () => ({ favoriteLimit: MAX_FAVORITE_CHANNELS, canUpsellFavoriteLimit: false });

export const withoutUpsell = (limit: { favoriteCount: number }) => ({
    ...limit,
    shouldShowUpsell: false,
    favoriteLimit: MAX_FAVORITE_CHANNELS,
    isAtLimit: limit.favoriteCount >= MAX_FAVORITE_CHANNELS,
});
