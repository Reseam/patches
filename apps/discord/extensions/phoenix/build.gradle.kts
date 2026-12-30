// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

dependencies {
    compileOnly(project(":shared:bundle"))
    compileOnly(project(":apps:discord:extensions:badge-vault-native"))
    compileOnly(project(":apps:discord:extensions:custom-themes-native"))
    compileOnly(project(":apps:discord:extensions:giphy-native"))
    compileOnly(project(":apps:discord:extensions:local-favorites-native"))
    compileOnly(project(":apps:discord:extensions:message-history-native"))
    compileOnly(project(":apps:discord:extensions:protobuf"))
    compileOnly(project(":apps:discord:extensions:reviews-native"))
    compileOnly(project(":apps:discord:extensions:translate-native"))
    implementation("app.reseam:phoenix-runtime:0.1.5")
}
