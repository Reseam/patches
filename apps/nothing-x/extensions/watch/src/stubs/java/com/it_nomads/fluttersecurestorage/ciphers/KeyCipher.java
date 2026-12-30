// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.it_nomads.fluttersecurestorage.ciphers;

import android.content.Context;
import javax.crypto.Cipher;

public interface KeyCipher {
    Cipher getCipher(Context context) throws Exception;
}
