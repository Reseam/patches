// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.twitch.appearance

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.twitch.theme.bindings.WebTheme

private const val WEB_ASSETS = "assets/public/assets/"
private const val WEB_VIEW = "Landroid/webkit/WebView;"
private const val SET = "Ljava/util/Set;"

/** Gives Twitch's web pages the theme's backgrounds, and returns how many web view clients serve them. */
internal fun PatchRuntime.themeWebPages(): Int {
    // Twitch's web pages read the same colors from a style that their web view clients add.
    val pageRequests = localPageRequests.all
    require(pageRequests.isNotEmpty()) { "No web view client serves Twitch's local web pages" }
    pageRequests.forEach { pageRequest ->
        pageRequest.after { returnValue(WebTheme.withTheme(result, param(0), string(DARK_BACKGROUND), string(LIGHT_BACKGROUND))) }
    }
    // WebView loads some pages, such as the notification settings, from twitch.tv, because the clients pass those
    // requests through. Each bridge also adds a script that runs at the start of every page it opens, through one
    // shared helper.
    val bridgeScriptAdder = bridgeScriptSetups.all
        .ifEmpty { error("No Capacitor bridge adds a document start script") }
        .map { it.point { invokeStatic { params(WEB_VIEW, Type.String, SET) } }.callee() }
        .distinctBy { it.descriptor }
        .singleOrNull() ?: error("Twitch's bridges no longer add their page script through one helper")
    bridgeScriptAdder.before {
        param(1).assign(WebTheme.withThemeScript(param(1), param(0), string(DARK_BACKGROUND), string(LIGHT_BACKGROUND)))
    }
    return pageRequests.size
}

// Both web view clients of Twitch's portals serve /wv/ paths from local portals-<path>.html or portals.html files.
private val localPageRequests = methods("localPageRequests") {
    name("shouldInterceptRequest")
    strings("/wv/", "portals-")
}

// Twitch's Capacitor bridges hand their bridge script to AndroidX WebKit's addDocumentStartJavaScript. R8 renames
// both bridge classes, so the target finds every bridge and the patch checks that they share the helper it hooks.
private val bridgeScriptSetups = methods("bridgeScriptSetups") {
    strings("DOCUMENT_START_SCRIPT")
    calls { params(WEB_VIEW, Type.String, SET) }
}

// Twitch's purple scale as its web stylesheets write it, by step. Step 1 has no app color.
private val stylesheetPurpleSteps = mapOf(
    "0d031c" to 2,
    "15052e" to 3,
    "23094e" to 4,
    "330c6e" to 5,
    "451093" to 6,
    "5c16c5" to 7,
    "772ce8" to 8,
    "9147ff" to 9,
    "a970ff" to 10,
    "bf94ff" to 11,
    "d1b3ff" to 12,
    "e3d1ff" to 13,
    "ede0ff" to 14,
    "f3ebff" to 15,
)

// The lookahead skips translucent colors such as #9147ff40, which start with a step.
private val stylesheetPurple = Regex(
    "#(${stylesheetPurpleSteps.keys.joinToString("|")})(?![0-9a-f])",
    RegexOption.IGNORE_CASE,
)

/** Points the purple steps that the web stylesheets hard-code at the pages' purple variables, and returns how many it changed. */
internal fun PatchRuntime.pointStylesheetPurplesAtVariables(): Int {
    var changed = 0
    for (path in files.list()) {
        if (!path.startsWith(WEB_ASSETS) || !path.endsWith(".css")) continue
        val stylesheet = files.read(path)?.decodeToString() ?: error("Cannot read $path")
        var purples = 0
        // The hard-coded color stays as the fallback.
        val themed = stylesheetPurple.replace(stylesheet) { purple ->
            purples++
            "var(--color-twitch-purple-${stylesheetPurpleSteps.getValue(purple.groupValues[1].lowercase())},${purple.value})"
        }
        if (purples == 0) continue
        files.write(path, themed.encodeToByteArray())
        changed += purples
    }
    require(changed > 0) { "The web stylesheets no longer hard-code Twitch purple" }
    return changed
}
