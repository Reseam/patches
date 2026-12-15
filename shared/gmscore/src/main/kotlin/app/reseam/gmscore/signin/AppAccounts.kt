// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("AppAccounts")

package app.reseam.gmscore.signin

import android.accounts.AccountManager
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import app.reseam.runtime.Export
import kotlin.concurrent.thread

/**
 * Deletes the Google logins patches before Reseam Keyring kept in the app itself. Android only lets
 * an app delete accounts of a type it declares, so [AppAccountsService] stays declared until then.
 */
@Export
fun deleteAppAccounts(context: Context) {
    thread {
        val service = ComponentName(context, AppAccountsService::class.java)
        if (context.packageManager.getComponentEnabledSetting(service) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) return@thread
        val manager = AccountManager.get(context)
        manager.getAccountsByType("${context.packageName}.google").forEach(manager::removeAccountExplicitly)
        context.packageManager.setComponentEnabledSetting(
            service,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
}

@Export
class AppAccountsService : Service() {
    override fun onBind(intent: Intent) = null
}
