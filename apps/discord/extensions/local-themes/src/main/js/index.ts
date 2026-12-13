// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import SelectivelySyncedUserSettingsStore from "discord:modules/user_settings/SelectivelySyncedUserSettingsStore.tsx";

// The Nitro theme picker shows locked themes as a preview; this one applies them.
export function withoutPreview(props: any) {
    return props.themeSelector === "nitro" ? { ...props, isPreview: false } : props;
}

// Discord keeps appearance changes on the phone only once "Sync across clients" is off, and syncs a theme
// otherwise. The first change turns that sync off, as the switch does, so themes stay on this phone.
export function withLocalAppearance(action: any) {
    const appearance = action.changes.appearance;
    if (appearance == null || appearance.shouldSync !== undefined || !SelectivelySyncedUserSettingsStore.shouldSync("appearance")) return action;
    return { ...action, changes: { ...action.changes, appearance: { ...appearance, shouldSync: false } } };
}
