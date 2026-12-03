package com.suhood.feature.focus

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * Rules for when Salah / Focus may treat a package as a block target.
 *
 * CRITICAL: never blanket-allow "com.android.*" — that incorrectly exempts
 * user apps such as Chrome (com.android.chrome).
 */
object BlockingPackageRules {

    /** Explicit system / OEM packages that must never be blocked. */
    private val ALWAYS_ALLOW = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.google.android.apps.nexuslauncher",
        "com.android.launcher",
        "com.android.launcher3",
        "com.miui.home",
        "com.mi.android.globallauncher",
        "com.poco.launcher",
        "com.huawei.android.launcher",
        "com.huawei.android.thememanager",
        "com.oppo.launcher",
        "com.coloros.launcher",
        "com.oneplus.launcher",
        "com.samsung.android.app.launcher",
        "com.sec.android.app.launcher",
        "com.teslacoilsw.launcher",
        "com.actionlauncher.playstore",
        "com.microsoft.launcher",
        "com.nothing.launcher",
        "com.realme.launcher",
        "com.bbk.launcher2",
        "com.vivo.launcher",
        "com.transsion.launcher",
        "com.android.vending",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.google.android.gsf.login",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.mms",
        "com.google.android.apps.messaging",
        "com.android.contacts",
        "com.google.android.contacts",
        "com.android.incallui",
        "com.android.emergency",
        "com.android.keychain",
        "com.android.providers.settings",
        "com.android.providers.media",
        "com.android.providers.downloads",
        "com.android.providers.contacts",
        "com.android.providers.calendar",
        "com.android.systemui.plugins",
        "com.android.intentresolver",
        "com.android.intentresolverlegacy",
        "com.miui.securitycenter",
        "com.miui.permcenter",
        "com.xiaomi.misettings",
        "com.samsung.android.app.cocktailbarservice",
        "com.samsung.android.honeyboard"
    )

    /** Safe system prefixes only — NOT "com.android." (would exempt Chrome). */
    private val SAFE_PREFIXES = listOf(
        "com.android.systemui",
        "com.android.providers.",
        "com.android.server.",
        "com.android.internal.",
        "com.google.android.permission",
        "com.google.android.packageinstaller",
        "com.miui.home",
        "com.miui.securitycenter",
        "com.xiaomi.misettings",
        "android."
    )

    fun isAllowlisted(packageName: String, suhoodPackage: String): Boolean {
        if (packageName.isBlank()) return true
        if (packageName == suhoodPackage) return true
        if (packageName in ALWAYS_ALLOW) return true
        if (SAFE_PREFIXES.any { packageName.startsWith(it) }) return true
        return false
    }

    fun isDefaultLauncher(context: Context, packageName: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolve = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            val launcher = resolve?.activityInfo?.packageName
            launcher != null && packageName == launcher
        } catch (_: Exception) {
            false
        }
    }

    fun isSafeSystemPackage(context: Context, packageName: String, suhoodPackage: String): Boolean {
        return isAllowlisted(packageName, suhoodPackage) || isDefaultLauncher(context, packageName)
    }

    /**
     * Match foreground package against the user-selected blocked set.
     * Exact match first, then child packages, then known app-family aliases
     * (Chrome, YouTube, Instagram, …) so OEM package variants still block.
     */
    fun matchesBlockedStrict(
        packageName: String,
        blocked: Set<String>,
        suhoodPackage: String,
        context: Context? = null
    ): Boolean {
        if (packageName.isBlank()) return false
        if (isAllowlisted(packageName, suhoodPackage)) return false
        if (context != null && isDefaultLauncher(context, packageName)) return false
        if (blocked.isEmpty()) return false

        // Exact package match
        if (packageName in blocked) return true

        // Child of selected base, or selected is child of fg base
        for (b in blocked) {
            if (b.isBlank()) continue
            if (packageName.startsWith("$b.")) return true
            if (b.startsWith("$packageName.") &&
                b.count { it == '.' } >= packageName.count { it == '.' }
            ) {
                return true
            }
        }

        // Known app families — if user selected any member, block common variants
        fun familySelected(vararg needles: String): Boolean =
            blocked.any { b -> needles.any { n -> b.contains(n, ignoreCase = true) } }

        fun fgMatches(vararg needles: String): Boolean =
            needles.any { packageName.contains(it, ignoreCase = true) }

        if (familySelected("instagram") && fgMatches("instagram")) return true
        if (familySelected("tiktok", "musically") && fgMatches("tiktok", "musically")) return true
        if (familySelected("youtube") && fgMatches("youtube")) return true
        if (familySelected("chrome") && fgMatches("chrome")) return true
        if (familySelected("facebook", "fb.messenger") && fgMatches("facebook", "messenger")) return true
        if (familySelected("snapchat") && fgMatches("snapchat")) return true
        if (familySelected("whatsapp") && fgMatches("whatsapp")) return true
        if (familySelected("twitter", "tweet") && fgMatches("twitter", "tweet")) return true
        if (familySelected("reddit") && fgMatches("reddit")) return true
        if (familySelected("netflix") && fgMatches("netflix")) return true
        if (familySelected("spotify") && fgMatches("spotify")) return true
        if (familySelected("telegram") && fgMatches("telegram")) return true
        if (familySelected("discord") && fgMatches("discord")) return true

        return false
    }
}
