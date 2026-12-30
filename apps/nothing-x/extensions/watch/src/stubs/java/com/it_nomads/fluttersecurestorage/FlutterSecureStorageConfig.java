// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.it_nomads.fluttersecurestorage;

import java.util.Map;

public class FlutterSecureStorageConfig {
    public FlutterSecureStorageConfig(Map<String, Object> options) {}

    public String getSharedPreferencesName() {
        throw new UnsupportedOperationException();
    }

    public String getSharedPreferencesKeyPrefix() {
        throw new UnsupportedOperationException();
    }
}
