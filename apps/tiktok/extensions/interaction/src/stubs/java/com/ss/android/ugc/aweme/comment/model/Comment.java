// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.ss.android.ugc.aweme.comment.model;

public abstract class Comment {
    public abstract String getCid();

    public abstract Boolean isCommentTranslatable();

    public abstract boolean isTranslated();
}
