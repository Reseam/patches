// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.redditclient

import app.reseam.patch.CodeScope
import app.reseam.patch.CompatiblePackage
import app.reseam.patch.MethodTarget
import app.reseam.patch.OptionPreset
import app.reseam.patch.PatchRuntime
import app.reseam.patch.ReseamPatch
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.redditclient.bindings.RedditClient

private const val REDREADER_CLIENT_ID = "yH0aTnJEt6qUgGn835B4vg"
private const val REDREADER_REDIRECT_URI = "redreader://rr_oauth_redir"
private const val REDREADER_USER_AGENT = "org.quantumbadger.redreader/1.25.1"

/** [loginScreen] loads Reddit's login page into its WebView. */
fun spoofClientFor(app: CompatiblePackage, loginScreen: MethodTarget, hooks: PatchRuntime.() -> Unit): ReseamPatch =
    patch(RedditClientPatchStrings.spoofClient) {
        description(RedditClientPatchStrings.spoofClientDescription)
        compatibleWith(app)
        val clientId = stringOption(
            "clientId",
            title = RedditClientPatchStrings.spoofClientClientId,
            description = RedditClientPatchStrings.spoofClientClientIdDescription,
            default = REDREADER_CLIENT_ID,
            required = true,
            presets = listOf(OptionPreset(RedditClientPatchStrings.redreader, REDREADER_CLIENT_ID)),
        )
        val redirectUri = stringOption(
            "redirectUri",
            title = RedditClientPatchStrings.spoofClientRedirectUri,
            description = RedditClientPatchStrings.spoofClientRedirectUriDescription,
            default = REDREADER_REDIRECT_URI,
            required = true,
            presets = listOf(OptionPreset(RedditClientPatchStrings.redreader, REDREADER_REDIRECT_URI)),
        )
        val userAgent = stringOption(
            "userAgent",
            title = RedditClientPatchStrings.spoofClientUserAgent,
            description = RedditClientPatchStrings.spoofClientUserAgentDescription,
            default = REDREADER_USER_AGENT,
            required = true,
            presets = listOf(OptionPreset(RedditClientPatchStrings.redreader, REDREADER_USER_AGENT)),
        )

        execute {
            RedditClient.clientId.implement { returnValue(string(options[clientId])) }
            RedditClient.redirectUri.implement { returnValue(string(options[redirectUri])) }
            RedditClient.userAgent.implement { returnValue(string(options[userAgent])) }
            logInThroughBrowser(loginScreen, options[redirectUri])
            hooks()
        }
    }

/** ssl.reddit.com redirects the token request to www.reddit.com, and the redirect drops its body. */
fun PatchRuntime.useCurrentTokenEndpoint() =
    replaceString("https://ssl.reddit.com/api/v1/access_token") { string("https://www.reddit.com/api/v1/access_token") }

fun PatchRuntime.replaceString(original: String, replacement: CodeScope.() -> ValueRef) {
    val loads = methods("loads of $original") { strings(original) }.points { string(original) }.all
    require(loads.isNotEmpty()) { "Nothing loads $original" }
    loads.forEach { load ->
        load.captureAs("value", Type.String).after { capture("value").assign(replacement()) }
    }
}
