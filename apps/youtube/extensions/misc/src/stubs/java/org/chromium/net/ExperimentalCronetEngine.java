// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package org.chromium.net;

public abstract class ExperimentalCronetEngine {
    public static class Builder {
        public Builder enableQuic(boolean value) {
            return this;
        }
    }
}
