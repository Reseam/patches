// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

reseamStrings { objectName = "app.reseam.patches.messenger.MessengerPatchStrings" }

dependencies {
    compileOnly(project(":shared:bundle:patch"))
    compileOnly(project(":shared:fonts:patch"))
    compileOnly(project(":shared:gmscore:patch"))
    compileOnly(project(":shared:meta:patch"))
}
