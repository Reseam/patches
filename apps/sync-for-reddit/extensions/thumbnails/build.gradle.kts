// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

dependencies {
    compileOnly(project(":shared:bundle"))
    compileOnly(project(":shared:reddit-client"))
    compileOnly("com.squareup.okhttp3:okhttp:5.0.0-alpha.8")
}
