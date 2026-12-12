// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { cloneElement, isValidElement } from "react";

const BUTTON_ICONS = new Set(["NitroWheelIcon", "ShopIcon"]);

const slotIcon = (slot: any): string | undefined => slot?.props?.children?.props?.icon?.type?.name;

function withoutChildren(node: any, drops: (child: any) => boolean): any {
    if (Array.isArray(node)) return node.filter(child => !drops(child)).map(child => withoutChildren(child, drops));
    if (!isValidElement<any>(node)) return node;
    return cloneElement(node, { children: withoutChildren(node.props.children, drops) });
}

function hasButton(node: any): boolean {
    if (Array.isArray(node)) return node.some(hasButton);
    if (!isValidElement<any>(node)) return false;
    const icon = slotIcon(node);
    return (icon !== undefined && BUTTON_ICONS.has(icon)) || hasButton(node.props.children);
}

export function withoutButton(card: any, icon: string) {
    const left = withoutChildren(card, slot => slotIcon(slot) === icon);
    return hasButton(left) ? left : null;
}

export function withoutNitroButton(bar: any) {
    return withoutChildren(bar, button => button?.key === "nitro");
}
