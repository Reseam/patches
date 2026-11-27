// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

export function instant<T extends { animated?: boolean }>(scrollData: T | null): T | null {
    return scrollData ? { ...scrollData, animated: false } : scrollData;
}
