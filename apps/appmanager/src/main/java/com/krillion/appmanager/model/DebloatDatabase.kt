package com.krillion.appmanager.model

/**
 * Base offline inspirada no Universal Android Debloater (UAD-NG) para avaliação segura de pacotes.
 */
object DebloatDatabase {
    private val entries: List<DebloatAdvice> = listOf(
        // Pacotes críticos marcados como UNSAFE para evitar falhas de sistema
        DebloatAdvice("com.android.systemui", DebloatTier.UNSAFE, "Critical Android System UI."),
        DebloatAdvice("com.android.settings", DebloatTier.UNSAFE, "Core Android Settings app."),
        DebloatAdvice("com.android.phone", DebloatTier.UNSAFE, "Telephony and mobile radio stack."),
        DebloatAdvice("com.android.providers.telephony", DebloatTier.UNSAFE, "SMS/MMS and APN telephony storage."),
        DebloatAdvice("com.android.providers.settings", DebloatTier.UNSAFE, "Core system preferences database."),
        DebloatAdvice("com.android.inputmethod", DebloatTier.EXPERT, "Default AOSP input method (keep a keyboard installed)."),
        DebloatAdvice("com.google.android.gms", DebloatTier.EXPERT, "Google Play Services (needed by many third-party apps)."),
        DebloatAdvice("com.android.vending", DebloatTier.EXPERT, "Google Play Store client."),

        // Telemetria e bloatware recomendado (Google / Meta / OEMs / Amazon / Microsoft)
        DebloatAdvice("com.google.android.feedback", DebloatTier.RECOMMENDED, "Google crash/feedback reporter."),
        DebloatAdvice("com.google.android.printservice.recommendation", DebloatTier.RECOMMENDED, "Print service discovery banner."),
        DebloatAdvice("com.google.android.apps.wellbeing", DebloatTier.RECOMMENDED, "Digital Wellbeing background usage tracker."),
        DebloatAdvice("com.google.android.marvin.talkback", DebloatTier.RECOMMENDED, "Accessibility screen reader (safe if unused)."),
        DebloatAdvice("com.google.mainline.telemetry", DebloatTier.RECOMMENDED, "Google Play Mainline telemetry module."),
        DebloatAdvice("com.google.android.adservices.api", DebloatTier.RECOMMENDED, "Android Privacy Sandbox ad-measurement module."),
        DebloatAdvice("com.google.android.as.oss", DebloatTier.ADVANCED, "Private Compute Services helper."),
        DebloatAdvice("com.google.android.apps.youtube.music", DebloatTier.RECOMMENDED, "Pre-installed YouTube Music client."),
        DebloatAdvice("com.google.android.videos", DebloatTier.RECOMMENDED, "Pre-installed Google TV / Movies app."),
        DebloatAdvice("com.google.android.apps.tachyon", DebloatTier.RECOMMENDED, "Google Meet pre-install."),
        DebloatAdvice("com.google.android.apps.docs", DebloatTier.RECOMMENDED, "Google Drive pre-install."),

        DebloatAdvice("com.facebook.system", DebloatTier.RECOMMENDED, "Meta App Installer system stub."),
        DebloatAdvice("com.facebook.appmanager", DebloatTier.RECOMMENDED, "Meta App Manager silent updater."),
        DebloatAdvice("com.facebook.services", DebloatTier.RECOMMENDED, "Meta background service helper."),
        DebloatAdvice("com.facebook.katana", DebloatTier.RECOMMENDED, "Pre-installed Facebook stub."),

        DebloatAdvice("com.samsung.android.bixby", DebloatTier.RECOMMENDED, "Samsung Bixby assistant services."),
        DebloatAdvice("com.samsung.android.app.spage", DebloatTier.RECOMMENDED, "Samsung Free / Daily launcher feed."),
        DebloatAdvice("com.samsung.android.arzone", DebloatTier.RECOMMENDED, "Samsung AR Zone camera add-ons."),
        DebloatAdvice("com.samsung.android.game.gametools", DebloatTier.RECOMMENDED, "Samsung Game Booster overlay."),
        DebloatAdvice("com.samsung.android.game.gos", DebloatTier.ADVANCED, "Samsung Game Optimizing Service."),
        DebloatAdvice("com.samsung.android.rubin.app", DebloatTier.RECOMMENDED, "Samsung Customization Service profiling."),
        DebloatAdvice("com.samsung.android.scloud", DebloatTier.RECOMMENDED, "Samsung Cloud sync client."),
        DebloatAdvice("com.samsung.android.mdx", DebloatTier.RECOMMENDED, "Samsung Link to Windows service."),
        DebloatAdvice("com.samsung.android.kidsinstaller", DebloatTier.RECOMMENDED, "Samsung Kids installer stub."),
        DebloatAdvice("com.samsung.android.knox.analytics", DebloatTier.ADVANCED, "Knox analytics collector."),

        DebloatAdvice("com.miui.analytics", DebloatTier.RECOMMENDED, "Xiaomi MIUI telemetry and ad analytics."),
        DebloatAdvice("com.miui.msa.global", DebloatTier.RECOMMENDED, "MIUI System Ads daemon."),
        DebloatAdvice("com.xiaomi.joyose", DebloatTier.ADVANCED, "Xiaomi tracking and game cloud control."),
        DebloatAdvice("com.xiaomi.mipicks", DebloatTier.RECOMMENDED, "Xiaomi GetApps store stub."),
        DebloatAdvice("com.miui.daemon", DebloatTier.RECOMMENDED, "MIUI background diagnostic telemetry."),
        DebloatAdvice("com.miui.yellowpage", DebloatTier.RECOMMENDED, "MIUI caller ID yellow pages plugin."),
        DebloatAdvice("com.miui.bugreport", DebloatTier.RECOMMENDED, "MIUI feedback and bug reporter."),

        DebloatAdvice("com.motorola.ccc.ota", DebloatTier.EXPERT, "Motorola OTA updater service."),
        DebloatAdvice("com.motorola.genie", DebloatTier.RECOMMENDED, "Motorola Device Help tips app."),
        DebloatAdvice("com.motorola.motocare", DebloatTier.RECOMMENDED, "Motorola device telemetry & diagnostics."),
        DebloatAdvice("com.motorola.brapps", DebloatTier.RECOMMENDED, "Motorola partner app installer."),
        DebloatAdvice("com.motorola.gamemode", DebloatTier.RECOMMENDED, "Motorola Moto Gametime overlay."),

        DebloatAdvice("com.amazon.mShop.android.shopping", DebloatTier.RECOMMENDED, "Pre-installed Amazon Shopping bloatware."),
        DebloatAdvice("com.amazon.appmanager", DebloatTier.RECOMMENDED, "Amazon partner stub."),
        DebloatAdvice("com.microsoft.appmanager", DebloatTier.RECOMMENDED, "Microsoft Your Phone / Link companion."),
        DebloatAdvice("com.netflix.partner.activation", DebloatTier.RECOMMENDED, "Netflix OEM pre-activation service."),
        DebloatAdvice("com.spotify.music", DebloatTier.RECOMMENDED, "Pre-installed Spotify stub."),
        DebloatAdvice("com.aura.oobe", DebloatTier.RECOMMENDED, "Carrier AppCloud/ironSource bloatware installer."),
    )

    fun lookup(packageName: String): DebloatAdvice? {
        val lower = packageName.lowercase()
        return entries
            .filter { lower == it.packagePrefix || lower.startsWith(it.packagePrefix) }
            .maxByOrNull { it.packagePrefix.length }
    }
}
