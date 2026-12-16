// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

import app.reseam.patch.BytecodeScope
import app.reseam.patch.PatchRuntime
import app.reseam.patch.before
import app.reseam.patch.methods
import app.reseam.patch.points
import app.reseam.patches.bundle.redirectInstanceCalls
import app.reseam.universal.permissions.bindings.SpoofedClients
import app.reseam.universal.permissions.bindings.SpoofedContent
import app.reseam.universal.permissions.bindings.SpoofedLoaders

private const val RESOLVER = "android.content.ContentResolver"
private const val CLIENT = "android.content.ContentProviderClient"
private const val CALENDAR_CONTRACT = "android.provider.CalendarContract"
private const val CURSOR_LOADER = "Landroid/content/CursorLoader;"
private val CURSOR_LOADER_PARAMETERS = arrayOf(
    "Landroid/content/Context;", "Landroid/net/Uri;", "[Ljava/lang/String;", "Ljava/lang/String;", "[Ljava/lang/String;", "Ljava/lang/String;",
)

internal fun BytecodeScope.redirectContent(): Int =
    with(SpoofedContent) {
        redirectInstanceCalls(
            query, insert, bulkInsert, update, delete, applyBatch, registerContentObserver,
            openInputStream, openFileDescriptor, openAssetFileDescriptor,
        ) +
            redirectCalls(RESOLVER, "query", queryCancellable) +
            redirectCalls(RESOLVER, "query", queryWithArgs)
    } + with(SpoofedClients) {
        redirectInstanceCalls(acquireContentProviderClient, acquireUnstableContentProviderClient, query, insert, bulkInsert, update, delete, applyBatch) +
            redirectCalls(RESOLVER, "acquireContentProviderClient", acquireContentProviderClientOf) +
            redirectCalls(RESOLVER, "acquireUnstableContentProviderClient", acquireUnstableContentProviderClientOf) +
            redirectCalls(CLIENT, "query", queryCancellable) +
            redirectCalls(CLIENT, "query", queryWithArgs)
    }

/** Platform helpers that query providers themselves, out of reach of the app's redirected calls. */
internal fun PatchRuntime.redirectPlatformQueries(): Int =
    redirectLoaderUris() + with(SpoofedLoaders) {
        bytecode.redirectInstanceCalls(setUri) +
            bytecode.redirectCalls($$"$$CALENDAR_CONTRACT$Instances", "query", queryInstances) +
            bytecode.redirectCalls($$"$$CALENDAR_CONTRACT$Instances", "query", queryInstancesMatching) +
            bytecode.redirectCalls($$"$$CALENDAR_CONTRACT$EventDays", "query", queryEventDays) +
            bytecode.redirectCalls($$"$$CALENDAR_CONTRACT$Reminders", "query", queryReminders) +
            bytecode.redirectCalls($$"$$CALENDAR_CONTRACT$Attendees", "query", queryAttendees) +
            bytecode.redirectCalls($$"android.provider.ContactsContract$Contacts", "openContactPhotoInputStream", openContactPhotoInputStream) +
            bytecode.redirectCalls($$"android.provider.ContactsContract$Contacts", "openContactPhotoInputStream", openContactPhotoInputStreamSized) +
            bytecode.redirectCalls($$"android.provider.ContactsContract$Contacts", "lookupContact", lookupContact) +
            bytecode.redirectCalls($$"android.provider.CallLog$Calls", "getLastOutgoingCall", getLastOutgoingCall)
    }

/**
 * The platform's loader queries the URI it was built with on its own, so a spoofed provider's URI becomes the
 * stand-in provider's before the loader gets it. points {} because constructor calls cannot be redirected.
 */
private fun PatchRuntime.redirectLoaderUris(): Int {
    val constructions = methods("CursorLoader constructions") {
        calls {
            owner(CURSOR_LOADER)
            name("<init>")
            params(*CURSOR_LOADER_PARAMETERS)
        }
    }.points("CursorLoader constructions") {
        invokeDirect {
            owner(CURSOR_LOADER)
            name("<init>")
            params(*CURSOR_LOADER_PARAMETERS)
        }
    }.all

    constructions.forEach { construction ->
        construction.captureArgumentAs("uri", 2).before { capture("uri").assign(SpoofedLoaders.loaderUri(capture("uri"))) }
    }
    return constructions.size
}
