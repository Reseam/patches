// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

// Without variations every account gets the experiment's default, which keeps video on.
const VIDEO_GUARD = "2026-08-video-guard";

export function createApexExperiment<Options extends { name: string; variations?: object }>(options: Options): Options {
    return options.name === VIDEO_GUARD ? { ...options, variations: {} } : options;
}
