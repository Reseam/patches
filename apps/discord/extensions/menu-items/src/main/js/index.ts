// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { intl, t } from "discord:intl/index.native.tsx";

type Icon = { name?: string };
type Row = { label: string; icon?: { props?: { IconComponent?: Icon } } };

function without(groups: Row[][] | null, isHidden: (row: Row) => boolean) {
    if (groups == null) return groups;
    return groups.map(group => group.filter(row => !isHidden(row))).filter(group => group.length > 0);
}

export function withoutRows(groups: Row[][] | null, icon: string) {
    return without(groups, row => row.icon?.props?.IconComponent?.name === icon);
}

export function withoutLabelledRow(groups: Row[][] | null, message: string) {
    return without(groups, row => row.label === intl.string(t[message]));
}

export function withoutItems(items: { IconComponent?: Icon }[], icon: string) {
    return items.filter(item => item.IconComponent?.name !== icon);
}

interface Sheet {
    message: {
        id: string;
        channel_id: string;
        content: string;
        author: { id: string; username: string; globalName?: string | null };
    };
    channel: { id: string };
}

let sheet: Sheet | null = null;

// Discord builds a menu's rows in the same call that renders it, so this is the menu being rendered.
export function LongPressMessageActionSheet(props: Sheet) {
    sheet = props;
}

export function shownSheet() {
    return sheet;
}
