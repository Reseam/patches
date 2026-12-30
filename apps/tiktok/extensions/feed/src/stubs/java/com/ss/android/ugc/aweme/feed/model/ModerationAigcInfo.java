// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.ss.android.ugc.aweme.feed.model;

public abstract class ModerationAigcInfo {
    public String moderationCreatorSegment;
    public abstract boolean isSuspectedAI();
}
