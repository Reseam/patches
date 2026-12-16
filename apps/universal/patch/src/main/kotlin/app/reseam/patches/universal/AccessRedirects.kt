// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

import app.reseam.patch.BytecodeScope
import app.reseam.patches.bundle.redirectInstanceCalls
import app.reseam.universal.permissions.bindings.SpoofedServices
import app.reseam.universal.permissions.bindings.SpoofedSettings
import app.reseam.universal.permissions.bindings.SpoofedWindows

private const val SETTINGS = "android.provider.Settings"
private const val SECURE_SETTINGS = $$"android.provider.Settings$Secure"
private const val ENVIRONMENT = "android.os.Environment"
private const val WINDOW_MANAGER = "android.view.WindowManager"

/** Redirects the special access checks, and what the app does with that access, for the spoofed permissions only. */
internal fun BytecodeScope.redirectSpecialAccess(spoofed: Set<String>): Int {
    fun given(vararg names: String, redirect: () -> Int) = if (names.any { permission(it) in spoofed }) redirect() else 0

    return given("SYSTEM_ALERT_WINDOW") { redirectCalls(SETTINGS, "canDrawOverlays", SpoofedSettings.canDrawOverlays) + redirectOverlays() } +
        given("WRITE_SETTINGS") { redirectCalls($$"android.provider.Settings$System", "canWrite", SpoofedSettings.canWrite) } +
        given("MANAGE_EXTERNAL_STORAGE") {
            redirectCalls(ENVIRONMENT, "isExternalStorageManager", SpoofedSettings.isExternalStorageManager) +
                redirectCalls(ENVIRONMENT, "isExternalStorageManager", SpoofedSettings.isExternalStorageManagerOf)
        } +
        given("BIND_VPN_SERVICE") { redirectCalls("android.net.VpnService", "prepare", SpoofedSettings.prepareVpn) } +
        given("REQUEST_INSTALL_PACKAGES") { redirectInstanceCalls(SpoofedSettings.canRequestPackageInstalls) } +
        given("REQUEST_IGNORE_BATTERY_OPTIMIZATIONS") { redirectInstanceCalls(SpoofedSettings.isIgnoringBatteryOptimizations) } +
        given("POST_NOTIFICATIONS") { redirectInstanceCalls(SpoofedSettings.areNotificationsEnabled) } +
        given("ACCESS_NOTIFICATION_POLICY") { redirectInstanceCalls(SpoofedSettings.isNotificationPolicyAccessGranted) } +
        given("BIND_NOTIFICATION_LISTENER_SERVICE") { redirectInstanceCalls(SpoofedSettings.isNotificationListenerAccessGranted) } +
        given("BIND_DEVICE_ADMIN") { redirectInstanceCalls(SpoofedSettings.isAdminActive) } +
        given("SCHEDULE_EXACT_ALARM", "USE_EXACT_ALARM") {
            with(SpoofedWindows) { redirectInstanceCalls(canScheduleExactAlarms, setExact, setExactAndAllowWhileIdle, setAlarmClock) }
        } +
        given("BIND_ACCESSIBILITY_SERVICE") { redirectInstanceCalls(SpoofedServices.getEnabledAccessibilityServiceList) } +
        given("BIND_INPUT_METHOD") { redirectInstanceCalls(SpoofedServices.getEnabledInputMethodList) } +
        given("BIND_ACCESSIBILITY_SERVICE", "BIND_NOTIFICATION_LISTENER_SERVICE", "BIND_INPUT_METHOD") {
            with(SpoofedServices) {
                redirectCalls(SECURE_SETTINGS, "getString", getSecureString) +
                    redirectCalls(SECURE_SETTINGS, "getInt", getSecureInt) +
                    redirectCalls(SECURE_SETTINGS, "getInt", getSecureIntOr)
            }
        }
}

/** Overlay windows, added through a window manager or a view manager, which the window manager is. */
private fun BytecodeScope.redirectOverlays(): Int =
    with(SpoofedWindows) {
        redirectInstanceCalls(addView, updateViewLayout, removeView, removeViewImmediate) +
            redirectInstanceCalls(WINDOW_MANAGER, addView, updateViewLayout, removeView)
    }
