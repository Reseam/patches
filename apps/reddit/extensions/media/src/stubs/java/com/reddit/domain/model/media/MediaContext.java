// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.reddit.domain.model.media;

import java.util.List;

public abstract class MediaContext {
    public abstract List<String> getSeedSubredditIds();
}
