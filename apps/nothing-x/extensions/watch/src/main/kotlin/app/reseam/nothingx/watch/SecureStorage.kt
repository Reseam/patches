// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.nothingx.watch

import android.content.Context
import android.util.Base64
import com.it_nomads.fluttersecurestorage.FlutterSecureStorageConfig
import com.it_nomads.fluttersecurestorage.ciphers.StorageCipherFactory

/**
 * Reads what the app's Flutter code stored encrypted. It uses the ciphers the storage recorded when it wrote,
 * because opening it with any others makes it encrypt everything again.
 */
internal class SecureStorage(private val context: Context) {
    private val config = FlutterSecureStorageConfig(emptyMap())
    private val entries = context.getSharedPreferences(config.sharedPreferencesName, Context.MODE_PRIVATE)

    private val cipher by lazy {
        val recorded = context.getSharedPreferences("FlutterSecureStorageConfiguration", Context.MODE_PRIVATE)
        val key = checkNotNull(recorded.getString("FlutterSecureSAlgorithmKey", null)) { "No recorded key cipher" }
        val storage = checkNotNull(recorded.getString("FlutterSecureSAlgorithmStorage", null)) { "No recorded storage cipher" }
        val ciphers = StorageCipherFactory(recorded, key, storage, config)
        ciphers.getSavedStorageCipher(context, ciphers.getSavedKeyCipher(context).getCipher(context))
    }

    fun read(name: String): String? =
        entries.getString("${config.sharedPreferencesKeyPrefix}_$name", null)
            ?.let { String(cipher.decrypt(Base64.decode(it, Base64.DEFAULT))) }
}
