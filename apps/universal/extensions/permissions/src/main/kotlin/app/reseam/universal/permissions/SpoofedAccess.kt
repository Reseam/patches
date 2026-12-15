// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedAccess")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.Manifest.permission.ACCESS_NOTIFICATION_POLICY
import android.Manifest.permission.BIND_ACCESSIBILITY_SERVICE
import android.Manifest.permission.BIND_DEVICE_ADMIN
import android.Manifest.permission.BIND_INPUT_METHOD
import android.Manifest.permission.BIND_NOTIFICATION_LISTENER_SERVICE
import android.Manifest.permission.BIND_VPN_SERVICE
import android.Manifest.permission.MANAGE_EXTERNAL_STORAGE
import android.Manifest.permission.POST_NOTIFICATIONS
import android.Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
import android.Manifest.permission.REQUEST_INSTALL_PACKAGES
import android.Manifest.permission.SCHEDULE_EXACT_ALARM
import android.Manifest.permission.SYSTEM_ALERT_WINDOW
import android.Manifest.permission.USE_EXACT_ALARM
import android.Manifest.permission.WRITE_SETTINGS
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.ViewManager
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodInfo
import android.view.inputmethod.InputMethodManager
import app.reseam.runtime.Export
import java.io.File
import java.util.Collections
import java.util.WeakHashMap

@Export
fun canDrawOverlays(context: Context): Boolean = isSpoofed(SYSTEM_ALERT_WINDOW) || Settings.canDrawOverlays(context)

@Export
fun canWrite(context: Context): Boolean = isSpoofed(WRITE_SETTINGS) || Settings.System.canWrite(context)

@Export
fun isExternalStorageManager(): Boolean = isSpoofed(MANAGE_EXTERNAL_STORAGE) || Environment.isExternalStorageManager()

@Export(name = "isExternalStorageManagerOf")
fun isExternalStorageManager(path: File): Boolean =
    isSpoofed(MANAGE_EXTERNAL_STORAGE) || Environment.isExternalStorageManager(path)

@Export
fun canRequestPackageInstalls(manager: PackageManager): Boolean =
    isSpoofed(REQUEST_INSTALL_PACKAGES) || manager.canRequestPackageInstalls()

@Export
fun isIgnoringBatteryOptimizations(manager: PowerManager, packageName: String): Boolean =
    isSpoofed(REQUEST_IGNORE_BATTERY_OPTIMIZATIONS) && isOwnPackage(packageName) ||
        manager.isIgnoringBatteryOptimizations(packageName)

@Export
fun areNotificationsEnabled(manager: NotificationManager): Boolean =
    isSpoofed(POST_NOTIFICATIONS) || manager.areNotificationsEnabled()

@Export
fun isNotificationPolicyAccessGranted(manager: NotificationManager): Boolean =
    isSpoofed(ACCESS_NOTIFICATION_POLICY) || manager.isNotificationPolicyAccessGranted

@Export
fun isNotificationListenerAccessGranted(manager: NotificationManager, listener: ComponentName): Boolean =
    isSpoofed(BIND_NOTIFICATION_LISTENER_SERVICE) && isOwnPackage(listener.packageName) ||
        manager.isNotificationListenerAccessGranted(listener)

@Export
fun isAdminActive(manager: DevicePolicyManager, admin: ComponentName): Boolean =
    isSpoofed(BIND_DEVICE_ADMIN) && isOwnPackage(admin.packageName) || manager.isAdminActive(admin)

/** Null means the app may already run its VPN, so it goes on without asking the user. */
@Export
fun prepareVpn(context: Context): Intent? = if (isSpoofed(BIND_VPN_SERVICE)) null else VpnService.prepare(context)

private fun isExactAlarmSpoofed() = isSpoofed(SCHEDULE_EXACT_ALARM) || isSpoofed(USE_EXACT_ALARM)

@Export
fun canScheduleExactAlarms(manager: AlarmManager): Boolean = isExactAlarmSpoofed() || manager.canScheduleExactAlarms()

/** Runs [exact], or [inexact] when Android refuses an exact alarm the app was told it may set. */
private inline fun exactly(exact: () -> Unit, inexact: () -> Unit) {
    try {
        exact()
    } catch (refused: SecurityException) {
        if (!isExactAlarmSpoofed()) throw refused
        inexact()
    }
}

@Export
fun setExact(manager: AlarmManager, type: Int, triggerAtMillis: Long, operation: PendingIntent) =
    exactly({ manager.setExact(type, triggerAtMillis, operation) }) { manager.set(type, triggerAtMillis, operation) }

@Export
fun setExactAndAllowWhileIdle(manager: AlarmManager, type: Int, triggerAtMillis: Long, operation: PendingIntent) =
    exactly({ manager.setExactAndAllowWhileIdle(type, triggerAtMillis, operation) }) {
        manager.setAndAllowWhileIdle(type, triggerAtMillis, operation)
    }

@Export
fun setAlarmClock(manager: AlarmManager, info: AlarmManager.AlarmClockInfo, operation: PendingIntent) =
    exactly({ manager.setAlarmClock(info, operation) }) {
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, info.triggerTime, operation)
    }

private val OVERLAY_TYPES = setOf(
    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    WindowManager.LayoutParams.TYPE_PHONE,
    WindowManager.LayoutParams.TYPE_PRIORITY_PHONE,
    WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
    WindowManager.LayoutParams.TYPE_SYSTEM_ERROR,
    WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY,
)

/** Overlay windows Android refused, which the app believes it shows. */
private val refusedWindows: MutableSet<View> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

@Export
fun addView(manager: ViewManager, view: View, params: ViewGroup.LayoutParams) {
    try {
        manager.addView(view, params)
    } catch (refused: RuntimeException) {
        val overlay = params is WindowManager.LayoutParams && params.type in OVERLAY_TYPES
        val denied = refused is WindowManager.BadTokenException || refused is SecurityException

        if (!overlay || !denied || !isSpoofed(SYSTEM_ALERT_WINDOW)) throw refused
        refusedWindows.add(view)
    }
}

@Export
fun updateViewLayout(manager: ViewManager, view: View, params: ViewGroup.LayoutParams) {
    if (view !in refusedWindows) manager.updateViewLayout(view, params)
}

@Export
fun removeView(manager: ViewManager, view: View) {
    if (!refusedWindows.remove(view)) manager.removeView(view)
}

@Export
fun removeViewImmediate(manager: WindowManager, view: View) {
    if (!refusedWindows.remove(view)) manager.removeViewImmediate(view)
}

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
