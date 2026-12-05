// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package org.chromium.net;

public abstract class UrlRequest {
    public abstract static class Builder {
        public abstract Builder addHeader(String header, String value);
    }
}
