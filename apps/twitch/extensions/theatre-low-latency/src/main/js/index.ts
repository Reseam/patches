// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

type LowLatencyChange = (enabled: boolean) => void;
type TheatreModes = { handleLowLatencyChange?: LowLatencyChange };
type SheetProps = { lowLatencyEnabled?: boolean; onLowLatencyChange?: LowLatencyChange };

// The theatre that rendered last is the one on screen.
let lowLatencyChange: LowLatencyChange | undefined;

// Low latency applies only to live streams, so videos keep the row hidden.
export function rememberLowLatencyChange(
    modes: TheatreModes | null | undefined,
    props: { videoType?: string } | null | undefined,
) {
    lowLatencyChange = (props?.videoType ?? "live") === "live" ? modes?.handleLowLatencyChange : undefined;
    return modes;
}

// Sheets outside the theatre pass no low latency state.
export function withLowLatencyToggle(props: SheetProps | null | undefined) {
    if (props == null || props.onLowLatencyChange != null || props.lowLatencyEnabled === undefined || lowLatencyChange === undefined) return props;
    return { ...props, onLowLatencyChange: lowLatencyChange };
}
