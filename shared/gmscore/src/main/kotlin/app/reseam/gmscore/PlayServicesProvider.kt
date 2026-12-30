// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PlayServicesProvider")

package app.reseam.gmscore

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import app.reseam.gmscore.settings.GmsCoreSettings
import app.reseam.gmscore.signin.TokenService
import app.reseam.gmscore.signin.builtInName
import app.reseam.runtime.Export

private const val GOOGLE = "com.google"
internal const val CHOICE_PLAY_SERVICES = "play_services"
internal const val CHOICE_GMSCORE = "gmscore"
private const val TOKEN_SERVICE = "com.google.android.gms.auth.GetToken"
private const val PLAY_SERVICES_USABLE = 0

@Volatile private var application: Context? = null

/**
 * Who serves the app's Play services calls. Read once per process: names the app already resolved
 * cannot move, so a new choice applies on the next start.
 */
private val servedByGmsCore: Boolean by lazy {
    servesGmsCore(application ?: error("Play services were used before the app started"), GmsCoreSettings.googleSignIn.value)
}

// Without usable Google Play services or a package name Reseam Keyring knows, GmsCore is the only way the app can sign in.
internal fun servesGmsCore(context: Context, choice: String): Boolean = choice == CHOICE_GMSCORE || !canUsePlayServices(context)

internal fun canUsePlayServices(context: Context): Boolean = isKnownToKeyring() && hasPlayServices(context)

/** Set while the app's own check runs, which must see the phone's Play services whoever serves the app. */
private val checkingPlayServices = ThreadLocal<Boolean>()

// The app closes when its own check fails, as it does on microG under Google's name.
private fun hasPlayServices(context: Context): Boolean {
    checkingPlayServices.set(true)
    return try {
        playServicesStatus(context) == PLAY_SERVICES_USABLE
    } finally {
        checkingPlayServices.remove()
    }
}

@Export external fun playServicesStatus(context: Context): Int

@Export
fun init(app: Application) {
    application = app
}

@Export
fun usesGmsCore(): Boolean = checkingPlayServices.get() != true && servedByGmsCore

/**
 * A Play services package, permission, account type or authority, as the serving app names it. A
 * name that is not Google's is already the serving app's and stays as it is.
 */
@Export
fun name(google: String): String = when {
    !google.startsWith(GOOGLE) -> google
    usesGmsCore() -> vendorGroupId() + google.removePrefix(GOOGLE)
    else -> builtInName(google)
}

@Export
fun uri(google: String): String {
    val rest = google.removePrefix("content://")
    val authority = rest.takeWhile { it != '/' && it != '?' && it != '#' }
    return "content://${name(authority)}${rest.removePrefix(authority)}"
}

@Export
fun tokenServicePackage(): String = if (usesGmsCore()) gmsCorePackageName() else application!!.packageName

@Export
fun tokenServiceClass(): String = if (usesGmsCore()) TOKEN_SERVICE else TokenService::class.java.name

internal fun isInstalled(context: Context, packageName: String): Boolean =
    try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
