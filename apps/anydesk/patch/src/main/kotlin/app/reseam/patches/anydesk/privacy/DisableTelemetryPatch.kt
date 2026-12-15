// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.privacy

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings
import app.reseam.patches.anydesk.core.mainActivity
import app.reseam.patches.anydesk.core.mainFragment

val disableTelemetry = patch(AnyDeskPatchStrings.disableTelemetry) {
    description(AnyDeskPatchStrings.disableTelemetryDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionPrivacy, AnyDeskSettings.disableTelemetry))

    execute {
        gate(AnyDeskSettings.disableTelemetry) {
            privacyStatementDueRead.after { capture("privacyStatementDue").assign(bool(false)) }
            telemetryConsentRead.after { capture("telemetryConsent").assign(bool(true)) }
            telemetryConsentSetter.before { param(0).assign(bool(false)) }
        }
    }
}

private val privacyStatementDue = method("privacyStatementDue") { strings("privacy_statement_shown"); returns(Type.Boolean) }

private val privacyStatementDueRead = mainActivity
    .method("onResume")
    .point { calls(privacyStatementDue) }
    .next { resultOf(Type.Boolean) }
    .captureAs("privacyStatementDue", Type.Boolean)

private val telemetryConsent = method("telemetryConsent") { calls { name("jniGetTelemetryConsent") } }

private val telemetryConsentRead = method("homeItems") {
    inClass(mainFragment)
    calls(telemetryConsent)
}
    .point { calls(telemetryConsent) }
    .next { resultOf(Type.Boolean) }
    .captureAs("telemetryConsent", Type.Boolean)

private val telemetryConsentSetter = method("telemetryConsentSetter") { calls { name("jniSetTelemetryConsent") } }
