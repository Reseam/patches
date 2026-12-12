// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

reseamStrings { objectName = "app.reseam.patches.discord.DiscordPatchStrings" }

// A patch jar bundles its dependencies whole, so only the runtime's name list ships here.
val phoenixRuntime = configurations.create("phoenixRuntime") { isTransitive = false }

dependencies {
    compileOnly(project(":shared:bundle:patch"))
    compileOnly(project(":apps:universal:patch"))
    phoenixRuntime("app.reseam:phoenix-runtime:0.1.2")
}

val phoenixNames = tasks.register<Sync>("phoenixNames") {
    from({ phoenixRuntime.map(::zipTree) }) { include("META-INF/phoenix/host-names.txt") }
    into(layout.buildDirectory.dir("generated/phoenix-names"))
}

sourceSets.main { resources.srcDir(phoenixNames) }
