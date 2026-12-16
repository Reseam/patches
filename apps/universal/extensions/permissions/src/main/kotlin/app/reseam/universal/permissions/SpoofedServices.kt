// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedServices")
@file:Suppress("unused")

package app.reseam.universal.permissions

import android.Manifest.permission.BIND_ACCESSIBILITY_SERVICE
import android.Manifest.permission.BIND_INPUT_METHOD
import android.Manifest.permission.BIND_NOTIFICATION_LISTENER_SERVICE
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.ContentResolver
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodInfo
import android.view.inputmethod.InputMethodManager
import app.reseam.runtime.Export

@Export
fun getEnabledAccessibilityServiceList(manager: AccessibilityManager, feedbackTypes: Int): List<AccessibilityServiceInfo> {
    val enabled = manager.getEnabledAccessibilityServiceList(feedbackTypes)
    if (!isSpoofed(BIND_ACCESSIBILITY_SERVICE)) return enabled

    val own = manager.installedAccessibilityServiceList.filter { service ->
        isOwnPackage(service.resolveInfo.serviceInfo.packageName) &&
            (feedbackTypes == AccessibilityServiceInfo.FEEDBACK_ALL_MASK || service.feedbackType and feedbackTypes != 0) &&
            enabled.none { it.id == service.id }
    }

    return enabled + own
}

@Export
fun getEnabledInputMethodList(manager: InputMethodManager): List<InputMethodInfo> {
    val enabled = manager.enabledInputMethodList
    if (!isSpoofed(BIND_INPUT_METHOD)) return enabled

    val own = manager.inputMethodList.filter { method -> isOwnPackage(method.packageName) && enabled.none { it.id == method.id } }
    return enabled + own
}

/** Secure settings that list the services the user enabled, with the permission each service is bound with. */
private val ENABLED_SERVICE_LISTS = mapOf(
    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES to BIND_ACCESSIBILITY_SERVICE,
    "enabled_notification_listeners" to BIND_NOTIFICATION_LISTENER_SERVICE,
    Settings.Secure.ENABLED_INPUT_METHODS to BIND_INPUT_METHOD,
)

@Export
fun getSecureString(resolver: ContentResolver, name: String): String? {
    val value = Settings.Secure.getString(resolver, name)
    val permission = ENABLED_SERVICE_LISTS[name] ?: return value
    if (!isSpoofed(permission)) return value

    val listed = value.orEmpty().split(':').filter(String::isNotEmpty)
    val missing = ownServices(permission).filter { service ->
        listed.none { ComponentName.unflattenFromString(it.substringBefore(';')) == service }
    }

    return (listed + missing.map(ComponentName::flattenToString)).joinToString(":")
}

@Export
@Throws(Settings.SettingNotFoundException::class)
fun getSecureInt(resolver: ContentResolver, name: String): Int =
    if (isAccessibilityEnabledSpoofed(name)) 1 else Settings.Secure.getInt(resolver, name)

@Export(name = "getSecureIntOr")
fun getSecureInt(resolver: ContentResolver, name: String, default: Int): Int =
    if (isAccessibilityEnabledSpoofed(name)) 1 else Settings.Secure.getInt(resolver, name, default)

private fun isAccessibilityEnabledSpoofed(name: String) =
    name == Settings.Secure.ACCESSIBILITY_ENABLED && isSpoofed(BIND_ACCESSIBILITY_SERVICE) &&
        ownServices(BIND_ACCESSIBILITY_SERVICE).isNotEmpty()

/** The app's own services that Android binds with [permission], such as its accessibility services. */
private fun ownServices(permission: String): List<ComponentName> {
    val app = application() ?: return emptyList()

    val services = runCatching {
        app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_SERVICES).services
    }.getOrNull().orEmpty()

    return services.filter { it.permission == permission }.map { ComponentName(it.packageName, it.name) }
}
