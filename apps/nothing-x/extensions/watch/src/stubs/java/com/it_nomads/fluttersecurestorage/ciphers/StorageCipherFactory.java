// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.it_nomads.fluttersecurestorage.ciphers;

import android.content.Context;
import android.content.SharedPreferences;
import com.it_nomads.fluttersecurestorage.FlutterSecureStorageConfig;
import javax.crypto.Cipher;

public class StorageCipherFactory {
    public StorageCipherFactory(
        SharedPreferences recorded, String keyAlgorithm, String storageAlgorithm, FlutterSecureStorageConfig config) {}

    public KeyCipher getSavedKeyCipher(Context context) throws Exception {
        throw new UnsupportedOperationException();
    }

    public StorageCipher getSavedStorageCipher(Context context, Cipher cipher) throws Exception {
        throw new UnsupportedOperationException();
    }
}
