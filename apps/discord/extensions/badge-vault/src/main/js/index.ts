// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { NativeModules } from "react-native";

interface VaultBadge {
    id: string;
    name: string;
    image: string;
}

interface BadgeRows {
    userId: string;
    badges: object[];
    catalogBadges?: object[];
}

const vault = NativeModules.ReseamBadgeVault;

// Discord draws a profile's catalog badges once it has them, its plain ones until then.
export function addVaultBadges(rows: BadgeRows): BadgeRows {
    const added: VaultBadge[] = JSON.parse(vault.badgesOf(rows.userId));
    if (added.length === 0) return rows;
    return {
        ...rows,
        badges: [...rows.badges, ...added.map(({ id, name, image }) => ({ id, description: name, iconSrc: image }))],
        catalogBadges: rows.catalogBadges && [
            ...rows.catalogBadges,
            ...added.map(({ id, name, image }) => ({ badge_id: id, name, simple_icon_raster_url: image })),
        ],
    };
}
