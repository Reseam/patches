// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { accessibilityLabelCalendarFormat, calendarFormat } from "discord:utils/DateUtils.tsx";
import SnowflakeUtils from "discord:utils/SnowflakeUtils.tsx";

export function withSeconds(content: any, args: any) {
    if (typeof content.timestamp !== "string") return content;
    const seconds = String(new Date(args.message.timestamp.valueOf()).getSeconds()).padStart(2, "0");
    return { ...content, timestamp: content.timestamp.replace(/\b(\d{1,2}:\d{2})(?![:\d])/, `$1:${seconds}`) };
}

export function withFullDate(stamp: any, message: { id?: string }, channel: { id: string }) {
    const date = new Date(SnowflakeUtils.extractTimestamp(message.id ?? channel.id));
    return { ...stamp, timestamp: calendarFormat(date), timestampAccessibilityLabel: accessibilityLabelCalendarFormat(date) };
}
