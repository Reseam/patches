// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.theme

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patches.x.core.COMPOSER
import app.reseam.patches.x.core.XColors
import app.reseam.patches.x.core.mainActivityAttachBaseContext
import app.reseam.patches.x.core.mainActivityOnCreate
import app.reseam.patches.x.core.composerAtEntry
import app.reseam.x.theme.bindings.TwitterWording
import app.reseam.x.theme.bindings.XTheme

// The Twitter bird on a 24-unit grid, from Simple Icons 9.21.0 (CC0-1.0).
private const val BIRD =
    "M21.543 7.104c.015.211.015.423.015.636 0 6.507-4.954 14.01-14.01 14.01v-.003A13.94 13.94 0 0 1 0 19.539a9.88 " +
        "9.88 0 0 0 7.287-2.041 4.93 4.93 0 0 1-4.6-3.42 4.916 4.916 0 0 0 2.223-.084A4.926 4.926 0 0 1 .96 9.167v-.062a4.887 " +
        "4.887 0 0 0 2.235.616A4.928 4.928 0 0 1 1.67 3.148 13.98 13.98 0 0 0 11.82 8.292a4.929 4.929 0 0 1 8.39-4.49 9.868 " +
        "9.868 0 0 0 3.128-1.196 4.941 4.941 0 0 1-2.165 2.724A9.828 9.828 0 0 0 24 4.555a10.019 10.019 0 0 1-2.457 2.549z"
private const val BIRD_GRID = 24f
private const val TWITTER_BLUE = "#FF1D9BF0"
internal const val TWITTER_NAME = "reseam_twitter_name"
private const val LAUNCHER_BACKGROUND = "reseam_twitter_blue"
private const val LAUNCHER_FOREGROUND = "reseam_twitter_launcher_foreground"
internal const val LAUNCHER_ICON = "reseam_twitter_launcher"
private const val SPLASH_ICON = "reseam_twitter_splash"
private const val SPLASH_THEME = "Theme.Reseam.TwitterSplash"
private const val REFRESH_LOGO = "reseam_twitter_refresh_logo"
private const val RESOURCES = "Landroid/content/res/Resources;"
private const val WORDING = "reseam_twitter_wording"

internal fun PatchRuntime.addTwitterBranding(appIdentity: Boolean) {
    // Each X logo gets a bird twin drawn at the share of the canvas the X takes, in the same fill so
    // the app tints it the same way; code that loads the logo loads the twin while the setting is on.
    val twins = mutableMapOf<UInt, UInt>()
    fun twin(drawable: String, coverage: Float) {
        val id = resources.id("drawable", drawable) ?: error("drawable/$drawable missing")
        twins[id] = addBirdTwin(drawable, coverage)
    }
    twin("ic_vector_twitter", 1f)
    twin("ic_vector_x", 1f)
    twin("ic_logo_x", 0.84f)
    twin("ic_stat_x", 0.9f)
    resources.id("raw", "x_refresh_logo")?.let { logo ->
        twins[logo] = resources.addFile("raw", REFRESH_LOGO, "res/raw/$REFRESH_LOGO.json", resource("twitter_refresh_logo.json"))
    }
    XTheme.twitterResource.implement {
        twins.forEach { (x, bird) -> whenEqual(param(0), int(x.toInt())) { returnValue(int(bird.toInt())) } }
        returnValue(param(0))
    }
    for (x in twins.keys) {
        methods("loads:$x") { literals(x.toLong()) }.points { literal(x.toLong()) }.forEach {
            captureAs("resource", Type.Int).after { capture("resource").assign(XTheme.branded(capture("resource"))) }
        }
    }

    resources.addString(TWITTER_NAME, "Twitter")
    resources.addColor(LAUNCHER_BACKGROUND, TWITTER_BLUE)
    resources.addFile("drawable", LAUNCHER_FOREGROUND, "res/drawable/$LAUNCHER_FOREGROUND.xml", birdVector(108f, 0.38f, "#FFFFFFFF").toByteArray())
    resources.addFile(
        "mipmap", LAUNCHER_ICON, "res/mipmap-anydpi-v26/$LAUNCHER_ICON.xml",
        ("""<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">""" +
            """<background android:drawable="@color/$LAUNCHER_BACKGROUND"/><foreground android:drawable="@drawable/$LAUNCHER_FOREGROUND"/>""" +
            """<monochrome android:drawable="@drawable/$LAUNCHER_FOREGROUND"/></adaptive-icon>""").toByteArray(),
        "anydpi-v26",
    )

    resources.addFile("drawable", SPLASH_ICON, "res/drawable/$SPLASH_ICON.xml", birdVector(108f, 0.45f, TWITTER_BLUE).toByteArray())
    val splashTheme = resources.style(SPLASH_THEME, parent = "@style/Theme.X.SplashScreen") {
        this["windowSplashScreenAnimatedIcon"] = "@drawable/$SPLASH_ICON"
    }
    XTheme.twitterSplashTheme.implement { returnValue(int(splashTheme.toInt())) }
    XTheme.twitterBlue.implement { returnValue(int(TWITTER_BLUE.removePrefix("#").toLong(16).toInt())) }
    mainActivityOnCreate.after { XTheme.applySplashBranding(thisObject) }

    addTwitterColors()
    addTwitterWording()
    if (appIdentity) useTwitterIdentity()
}

// Android takes both from the manifest's resource ids. Changing what the ids point to works in a mounted build too.
private fun PatchRuntime.useTwitterIdentity() {
    resources.setString("APP_NAME", "Twitter")
    for (icon in listOf("ic_launcher", "ic_launcher_round")) resources.add("mipmap", icon, "@mipmap/$LAUNCHER_ICON", "anydpi-v26")
}

private fun PatchRuntime.addTwitterColors() {
    XTheme.brandColor.implement {
        returnValue(call(currentThemeColors, param(0).cast(COMPOSER), int(0)).field(themePrimary))
    }
    resources.id("raw", "x_refresh_logo")?.let { logo ->
        val homeTopBarLogo = method("homeTopBarLogo") { literals(logo.toLong()) }
        val composer = homeTopBarLogo.composerAtEntry()
        homeTopBarLogo.point { field { owner(XColors.colors.descriptor); type(Type.Long) } }
            .captureAs("tint")
            .after { whenTrue(XTheme.twitter()) { capture("tint").assign(XTheme.brandColor(local(composer))) } }
    }
    val composer = scrollingTabs.composerAtEntry()
    scrollingTabs.point { invokeDirect { name("<init>"); hasParam(Type.Long) } }
        .captureArgumentAs("color", 3)
        .before { whenTrue(XTheme.twitter()) { capture("color").assign(XTheme.brandColor(local(composer))) } }
}

private val tabRow = klass("tabRow") { strings("currentTabWidth", "indicatorOffset") }
private val themePrimary = method("defaultTabIndicator") {
    inClass(tabRow)
    accesses { owner(themeColors.descriptor) }
}.field("themePrimary") { owner(themeColors.descriptor); type(Type.Long) }

private val scrollingTabs = method("scrollingTabs") {
    calls { owner(tabRow.descriptor) }
    accesses { owner(XColors.colors.descriptor) }
    hasParam(COMPOSER)
}

private val currentThemeColors = method("currentThemeColors") {
    returns(themeColors.descriptor)
    params(COMPOSER, Type.Int)
}

// Twitter's wording for the strings people see most (research/x/tools/twitter_wording.py): Twitter's own text and
// translations where the string kept its Twitter-era name, else X's English rewritten. A string X has reworded
// since keeps X's text, so the table never overrides a meaning it was not written for.
private fun PatchRuntime.addTwitterWording() {
    val rows = resource("twitter_wording.tsv").decodeToString().lines().filter { it.isNotEmpty() }.map { it.split('\t', limit = 3) }
    val current = rows.filter { (name, qualifier, text) -> qualifier == "x" && resources.getString(name)?.escapeTsv() == text }
        .map { it[0] }.toSet()
    val table = rows.filter { (name, qualifier) -> name in current && qualifier != "x" }.joinToString("") { it.joinToString("\t", postfix = "\n") }
    val wording = resources.addFile("raw", WORDING, "res/raw/$WORDING.tsv", table.toByteArray())
    TwitterWording.wordingResource.implement { returnValue(int(wording.toInt())) }
    mainActivityAttachBaseContext.before { param(0).assign(TwitterWording.wrap(param(0))) }
    // Notifications and their channels take their text from the application, not from an activity.
    xApplication.addMethod("getResources", "()$RESOURCES") {
        returnValue(TwitterWording.wrapResources(thisObject.callSuper("android.app.Application", "getResources", "()$RESOURCES")))
    }
    announcementChannel.point { string("X") }
        .captureAs("name")
        .after { whenTrue(XTheme.twitter()) { capture("name").assign(string("Twitter")) } }
}

private fun String.escapeTsv(): String = replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")

private val xApplication = klass("com.x.android.XApplication")

private val announcementChannel = method("announcementChannel") { strings("com_appboy_default_notification_channel", "X") }

private object TwitterBrandingResources

private fun resource(name: String): ByteArray =
    TwitterBrandingResources::class.java.getResourceAsStream("/reseam-x/$name")?.use { it.readBytes() }
        ?: error("reseam-x/$name missing from patch jar resources")

private fun PatchRuntime.addBirdTwin(drawable: String, coverage: Float): UInt {
    val (viewport, fill) = resources.xml("drawable", drawable).use { xml ->
        val viewport = xml.root["android:viewportWidth"]?.toFloat() ?: error("drawable/$drawable has no viewport")
        viewport to (xml.findByTag("path").firstNotNullOfOrNull { it["android:fillColor"] } ?: error("drawable/$drawable has no fill"))
    }
    val name = "reseam_twitter_$drawable"
    return resources.addFile("drawable", name, "res/drawable/$name.xml", birdVector(viewport, coverage, fill).toByteArray())
}

private fun birdVector(viewport: Float, coverage: Float, fill: String): String {
    val (scale, offset) = placement(viewport, coverage)
    return """<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="${viewport}dp" android:height="${viewport}dp" android:viewportWidth="$viewport" android:viewportHeight="$viewport">""" +
        """<group android:scaleX="$scale" android:scaleY="$scale" android:translateX="$offset" android:translateY="$offset">""" +
        """<path android:fillColor="$fill" android:pathData="$BIRD"/></group></vector>"""
}

private fun placement(viewport: Float, coverage: Float): Pair<Float, Float> {
    val scale = viewport * coverage / BIRD_GRID
    return scale to (viewport - BIRD_GRID * scale) / 2
}
