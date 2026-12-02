// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.tracking

import app.reseam.messenger.privacy.bindings.Analytics
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.TrackingSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

private const val UPLOADERS = "com.facebook.analytics2.logger"
private const val XANALYTICS = "com.facebook.xanalytics.XAnalyticsNative"
private const val START_NOT_STICKY = 2

val blockAnalytics = patch(MessengerPatchStrings.blockAnalytics) {
    description(MessengerPatchStrings.blockAnalyticsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(
        messengerSettings,
        section(
            MessengerSettingsPages.Privacy,
            MessengerStrings.sectionTracking,
            TrackingSettings.blockAnalyticsUploads,
            TrackingSettings.blockAttentionTime,
            TrackingSettings.blockInboxAdLogs,
            TrackingSettings.blockLiveConnectionLogs,
        ),
    )

    execute {
        // Events are only filled when sampled, so the unsampled event makes them no-ops.
        eventFactory.before { whenTrue(Analytics.blocked(param(1))) { returnValue(staticField(unsampledEvent)) } }
        gate(TrackingSettings.blockInboxAdLogs) { inboxImpressions.forEach { alwaysReturn() } }

        gate(TrackingSettings.blockAnalyticsUploads) {
            uploadJobs.forEach { it.alwaysReturn(false) }
            uploadServices.forEach {
                it.before {
                    thisObject.callVirtual("android.app.Service", "stopSelf", proto(Type.Void, Type.Int), param(2))
                    returnValue(int(START_NOT_STICKY))
                }
            }
            uploadRetry.alwaysReturn()
            xAnalyticsUploads.forEach { uploads -> uploads.forEach { skip() } }
        }

        mqttPublish.before { whenTrue(Analytics.dropsTopic(param(3))) { returnValue(staticField(unpublished)) } }
        // Without the health report the keepalive has to stay a plain ping.
        gate(TrackingSettings.blockLiveConnectionLogs) { keepaliveReport.after { capture("report").assign(bool(false)) } }
    }
}

private val eventFactory = method("eventFactory") {
    strings("EventBuilder was not acquired: BaseParameters null.")
    paramCount(2)
    param(1, Type.String)
}

private val unsampledEvent = eventFactory.point { opcode(Opcode.SGET_OBJECT); field { owner(eventFactory.owner) } }.field()

// Which chats, ads and units were on screen; it only feeds impression loggers.
private val inboxAdImpressions = method("inboxAdImpressions") { strings("messenger_inbox_ads") }

private val inboxImpressions = methods("inboxImpressions") {
    inClass(klass(inboxAdImpressions.owner))
    returns(Type.Void)
    custom { name != "<init>" }
}

// The native analytics batch only leaves the phone when Java starts its upload.
private val xAnalyticsUploads = listOf("kickOffUpload", "resumeUploading").map { upload ->
    methods("xAnalytics $upload") { calls { owner(XANALYTICS); name(upload) } }
        .points { invokeVirtual { owner(XANALYTICS); name(upload) } }
}

private val uploadJobs = listOf("legacy.uploader.LollipopUploadService", "service.LollipopUploadSafeService")
    .map { klass("$UPLOADERS.$it").method("onStartJob") }

private val uploadServices = listOf(
    "legacy.uploader.LollipopUploadService",
    "service.LollipopUploadSafeService",
    "legacy.uploader.AlarmBasedUploadService",
    "GooglePlayUploadService",
).map { klass("$UPLOADERS.$it").method("onStartCommand") }

private val uploadRetry = klass("$UPLOADERS.legacy.uploader.HighPriUploadRetryReceiver").method("onReceive")

private val mqttKeepalive = method("mqttKeepalive") { strings("exception/send_keepalive") }

private val keepaliveReport = mqttKeepalive.point { opcode(Opcode.IGET_BOOLEAN) }.captureAs("report")

// The keepalive's report goes out through the client's own publish, the only call it makes with a payload.
private val mqttPublish = mqttKeepalive.point { invokeVirtual { hasParam("[B") } }.callee("mqttPublish")

// What the publish answers when there's no connection, its first return, read straight from a singleton.
private val unpublished = mqttPublish.point { opcode(Opcode.RETURN_OBJECT) }.previous { opcode(Opcode.SGET_OBJECT) }.field()
