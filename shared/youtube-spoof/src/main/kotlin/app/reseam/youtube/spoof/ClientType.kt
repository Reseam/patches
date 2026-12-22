// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.spoof

import android.net.Uri
import app.reseam.youtube.web.WebPlayer
import app.reseam.youtubespoof.settings.SpoofStrings

internal enum class ClientType(
    val settingValue: String,
    val clientName: String,
    val clientId: Int,
    val userAgent: String,
    val friendlyName: String,
    val usesWebPlayer: Boolean,
    val sabr: Boolean,
    private val displayLabel: () -> String,
    val clientVersion: String? = null,
    val deviceMake: String? = null,
    val deviceModel: String? = null,
    val osName: String? = null,
    val osVersion: String? = null,
    val androidSdkVersion: Int? = null,
    // Keeps the app's own streams and supplies the integrity token the native client cannot mint,
    // rather than requesting streams from an alternate client.
    val native: Boolean = false,
    // Returns every audio track whatever the request language; otherwise only the track matching it.
    val multiAudioTracks: Boolean = false,
    // Sends the signed-in account's token, so the client is skipped while signed out.
    val requiresAccount: Boolean = false,
) {
    TV(
        "tv",
        "TVHTML5",
        7,
        TvProfile.USER_AGENT,
        "TV (SABR)",
        true,
        true,
        { SpoofStrings.spoofClientTv },
        multiAudioTracks = true,
        requiresAccount = true,
    ),
    SAMSUNG_TV(
        "samsung_tv",
        "TVHTML5",
        7,
        TvProfile.SAMSUNG_USER_AGENT,
        "Samsung TV (SABR)",
        true,
        true,
        { SpoofStrings.spoofClientSamsungTv },
        multiAudioTracks = true,
    ),
    VISIONOS(
        "visionos",
        "VISIONOS",
        101,
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15",
        "visionOS",
        false,
        false,
        { SpoofStrings.spoofClientVisionos },
        clientVersion = "1.02",
        deviceMake = "Apple",
        deviceModel = "RealityDevice17,1",
        osName = "visionOS",
        osVersion = "26.5.23O471",
        multiAudioTracks = true,
    ),
    WEB(
        "web",
        "WEB",
        1,
        WebPlayer.USER_AGENT,
        "Web (SABR)",
        true,
        true,
        { SpoofStrings.spoofClientWeb },
        multiAudioTracks = true,
    ),
    ANDROID(
        "android",
        "ANDROID",
        3,
        "com.google.android.youtube/21.40.166 (Linux; U; Android 15) gzip",
        "Android",
        false,
        true,
        { SpoofStrings.spoofClientAndroid },
        native = true,
        multiAudioTracks = true,
    ),
    TV_SIMPLY(
        "tv_simply",
        "TVHTML5_SIMPLY",
        75,
        WebPlayer.USER_AGENT,
        "TV Simply",
        true,
        false,
        { SpoofStrings.spoofClientTvSimply },
        clientVersion = "1.0",
        multiAudioTracks = true,
    ),
    IOS_PRODUCER(
        "ios_producer",
        "IOS_PRODUCER",
        92,
        "com.google.ios.youtubeproducer/0.147.945 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
        "iOS Producer",
        false,
        false,
        { SpoofStrings.spoofClientIosProducer },
        clientVersion = "0.147.945",
        deviceMake = "Apple",
        deviceModel = "iPhone16,2",
        osName = "iPhone",
        osVersion = "18.3.2.22D82",
    ),
    WEB_LIVE_APPS(
        "web_live_apps",
        "WEB_LIVE_APPS",
        102,
        WebPlayer.USER_AGENT,
        "Web Live Apps",
        true,
        false,
        { SpoofStrings.spoofClientWebLiveApps },
        clientVersion = "1.20261205.00.00",
    ),
    WEB_KIDS(
        "web_kids",
        "WEB_KIDS",
        76,
        WebPlayer.USER_AGENT,
        "Web Kids",
        true,
        false,
        { SpoofStrings.spoofClientWebKids },
        clientVersion = "2.20261204.11.00",
    ),
    ANDROID_CREATOR(
        "android_creator",
        "ANDROID_CREATOR",
        14,
        "com.google.android.apps.youtube.creator/26.49.100 (Linux; U; Android 17; en_US; Pixel 10 Pro Build/DP11.261109.008) gzip",
        "Android Creator",
        false,
        false,
        { SpoofStrings.spoofClientAndroidCreator },
        clientVersion = "26.49.100",
        deviceMake = "Google",
        deviceModel = "Pixel 10 Pro",
        osName = "Android",
        osVersion = "17",
        androidSdkVersion = 37,
        requiresAccount = true,
    ),
    TV_UNPLUGGED(
        "tv_unplugged",
        "TVHTML5_UNPLUGGED",
        65,
        "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/25.lts.30.1034943-gold (unlike Gecko), Unknown_TV_Unknown_0/Unknown (Unknown, Unknown)",
        "TV Unplugged",
        true,
        false,
        { SpoofStrings.spoofClientTvUnplugged },
        clientVersion = "6.36",
        multiAudioTracks = true,
        requiresAccount = true,
    );

    val displayName: String
        get() = displayLabel()
}

internal fun issuedDirectUrl(uri: Uri): Boolean {
    if (uri.path != "/videoplayback") return false
    val host = uri.host ?: return false
    val name = uri.getQueryParameter("c") ?: return false
    return host.endsWith(".googlevideo.com") &&
        ClientType.entries.any { !it.sabr && it.clientName == name }
}

internal fun clientFromSetting(value: String): ClientType =
    ClientType.entries.firstOrNull { it.settingValue == value } ?: ClientType.WEB
