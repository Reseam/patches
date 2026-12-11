// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.gmscore

import android.app.AlertDialog
import android.content.Context
import app.reseam.bundle.isNightMode

internal fun Context.themedDialog(): AlertDialog.Builder =
    AlertDialog.Builder(
        this,
        if (resources.isNightMode()) android.R.style.Theme_DeviceDefault_Dialog_Alert
        else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert,
    )
