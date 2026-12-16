// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedSettings")
@file:Suppress("unused")

package app.reseam.universal.permissions

import android.Manifest.permission.ACCESS_NOTIFICATION_POLICY
import android.Manifest.permission.BIND_DEVICE_ADMIN
import android.Manifest.permission.BIND_NOTIFICATION_LISTENER_SERVICE
import android.Manifest.permission.BIND_VPN_SERVICE
import android.Manifest.permission.MANAGE_EXTERNAL_STORAGE
import android.Manifest.permission.POST_NOTIFICATIONS
import android.Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
import android.Manifest.permission.REQUEST_INSTALL_PACKAGES
import android.Manifest.permission.SYSTEM_ALERT_WINDOW
import android.Manifest.permission.WRITE_SETTINGS
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import app.reseam.runtime.Export
import java.io.File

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
