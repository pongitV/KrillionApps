package com.krillion.appmanager.model

/**
 * Scanner offline de SDKs de telemetria, crashlytics e anúncios nos componentes declarados no manifest.
 */
object TrackerScannerEngine {
    private val signatures: List<Pair<String, String>> = listOf(
        "Firebase Analytics" to "com.google.firebase.analytics",
        "Firebase Crashlytics" to "com.google.firebase.crashlytics",
        "Google AdMob / Ads" to "com.google.android.gms.ads",
        "Google Measurement" to "com.google.android.gms.measurement",
        "Meta / Facebook SDK" to "com.facebook.",
        "AppsFlyer" to "com.appsflyer",
        "Adjust" to "com.adjust.sdk",
        "Branch.io" to "io.branch",
        "OneSignal" to "com.onesignal",
        "Sentry" to "io.sentry",
        "AppLovin" to "com.applovin",
        "Unity Ads" to "com.unity3d.ads",
        "ironSource" to "com.ironsource",
        "Mixpanel" to "com.mixpanel",
        "Amplitude" to "com.amplitude",
        "Flurry" to "com.flurry",
        "Bugsnag" to "com.bugsnag",
        "Braze" to "com.braze",
        "CleverTap" to "com.clevertap",
        "Huawei HMS Analytics" to "com.huawei.hms.analytics",
        "Xiaomi MiStat" to "com.xiaomi.stat",
        "Yandex AppMetrica" to "com.yandex.metrica",
        "ByteDance Pangle" to "com.bytedance.sdk.openadsdk",
        "Vungle / Liftoff" to "com.vungle",
        "Chartboost" to "com.chartboost",
        "MoEngage" to "com.moengage",
    )

    fun scanComponents(components: List<ComponentEntry>): List<TrackerHit> {
        if (components.isEmpty()) return emptyList()
        val hits = linkedMapOf<String, TrackerHit>()
        for (comp in components) {
            val lower = comp.name.lowercase()
            for ((trackerName, prefix) in signatures) {
                if (lower.startsWith(prefix) || lower.contains(prefix)) {
                    hits.putIfAbsent(trackerName, TrackerHit(trackerName = trackerName, matchedClass = comp.name))
                }
            }
        }
        return hits.values.toList()
    }
}
