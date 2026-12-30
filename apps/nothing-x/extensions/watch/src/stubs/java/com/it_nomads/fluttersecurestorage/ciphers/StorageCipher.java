// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.it_nomads.fluttersecurestorage.ciphers;

public interface StorageCipher {
    byte[] decrypt(byte[] input) throws Exception;
}
