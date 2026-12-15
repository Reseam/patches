// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore.signin

import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import java.io.File

private const val KEYRING_PACKAGE = "app.reseam.keyring"
internal const val KEYRING_ASSET = "reseam-patches/keyring.apk"
internal const val ACCOUNT_TYPE = "app.reseam.keyring.google"

/** [FAKE] is another app under Reseam Keyring's name, told apart by its signature; only the user can remove it. */
internal enum class KeyringStatus { READY, NEEDS_INSTALL, FAKE }

@Suppress("DEPRECATION")
internal fun Context.keyringStatus(): KeyringStatus {
    val installed = try {
        packageManager.getPackageInfo(KEYRING_PACKAGE, PackageManager.GET_SIGNATURES)
    } catch (_: PackageManager.NameNotFoundException) {
        return KeyringStatus.NEEDS_INSTALL
    }
    val shipped = shippedKeyring()
    return when {
        !installed.signatures.contentEquals(shipped.signatures) -> KeyringStatus.FAKE
        installed.versionCode < shipped.versionCode -> KeyringStatus.NEEDS_INSTALL
        else -> KeyringStatus.READY
    }
}

@Suppress("DEPRECATION")
private fun Context.shippedKeyring(): PackageInfo {
    val apk = File.createTempFile("keyring", ".apk", cacheDir)
    return try {
        assets.open(KEYRING_ASSET).use { asset -> apk.outputStream().use(asset::copyTo) }
        packageManager.getPackageArchiveInfo(apk.path, PackageManager.GET_SIGNATURES)!!
    } finally {
        apk.delete()
    }
}

internal fun Context.installKeyring(status: PendingIntent) {
    val installer = packageManager.packageInstaller
    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
    params.setAppPackageName(KEYRING_PACKAGE)
    installer.openSession(installer.createSession(params)).use { session ->
        assets.open(KEYRING_ASSET).use { asset -> session.openWrite("keyring.apk", 0, -1).use(asset::copyTo) }
        session.commit(status.intentSender)
    }
}
