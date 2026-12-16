// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.reddit.domain.model;

public class RedditVideo {
    public RedditVideo(
            String packagedMp4Url,
            String dashUrl,
            int duration,
            String fallBackUrl,
            int height,
            int width,
            String hlsUrl,
            boolean isGif,
            String scrubbedMediaUrl,
            String transcodingStatus,
            String downloadUrl,
            PlaybackMp4s playbackMp4s) {}

    public int getDuration() {
        return 0;
    }

    public String getFallBackUrl() {
        return null;
    }

    public int getHeight() {
        return 0;
    }

    public int getWidth() {
        return 0;
    }

    public String getScrubbedMediaUrl() {
        return null;
    }

    public String getTranscodingStatus() {
        return null;
    }

    public String getDownloadUrl() {
        return null;
    }
}
