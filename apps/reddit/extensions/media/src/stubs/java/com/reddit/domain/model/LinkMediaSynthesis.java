// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.reddit.domain.model;

public class LinkMediaSynthesis {
    public LinkMediaSynthesis(
            String state,
            String mediaId,
            int width,
            int height,
            String hlsUrl,
            String dashUrl,
            String stillUrl,
            String packagedMp4Url,
            PlaybackMp4s playbackMp4s,
            LinkMediaSynthesisExperimentVariant experimentVariant) {}

    public String getState() {
        return null;
    }

    public String getMediaId() {
        return null;
    }

    public int getWidth() {
        return 0;
    }

    public int getHeight() {
        return 0;
    }

    public String getStillUrl() {
        return null;
    }

    public LinkMediaSynthesisExperimentVariant getExperimentVariant() {
        return null;
    }
}
