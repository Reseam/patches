// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.core

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.invoke

const val MESSENGER_PACKAGE = "com.facebook.orca"

val MESSENGER: CompatiblePackage = MESSENGER_PACKAGE("588.1.0.66.98")

// The original signer; later releases add a rotated key, but Google's servers know the app by this one.
const val MESSENGER_SIGNATURE = "8a3c4b262d721acd49a4bf97d5213199c86fa2b9"

const val THREAD_KEY = "com.facebook.messaging.model.threadkey.ThreadKey"
const val THREAD_SUMMARY = "com.facebook.messaging.model.threads.ThreadSummary"
const val MESSAGE = "com.facebook.messaging.model.messages.Message"
const val USER = "com.facebook.user.model.User"
const val USER_KEY = "com.facebook.user.model.UserKey"
const val USER_SESSION = "com.facebook.auth.usersession.FbUserSession"
const val FRAGMENT = "androidx.fragment.app.Fragment"
const val IMMUTABLE_LIST = "com.google.common.collect.ImmutableList"
const val IMMUTABLE_LIST_BUILDER = "com.google.common.collect.ImmutableList\$Builder"
