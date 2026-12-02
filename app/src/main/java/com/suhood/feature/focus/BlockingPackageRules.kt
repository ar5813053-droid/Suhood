package com.suhood.feature.focus

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/**
 * Strict rules for when Salah / Focus may treat a package as a block target.
 * False positives on launcher / SystemUI / Suhood itself must never happen.
 */
object BlockingPackageRules {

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
        "com.android.vending", // Play Store
        "com.google.android.gms",
        "com.google.android.gsf",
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
        "com.android.providers.downloads"
    )

    fun isAllowlisted(packageName: String, suhoodPackage: String): Boolean {
        if (packageName.isBlank()) return true
        if (packageName == suhoodPackage) return true
        if (packageName in ALWAYS_ALLOW) return true
        // Common system / OEM prefixes that must never be blocked
        val prefixes = listOf(
            "com.android.",
            "android.",
            "com.google.android.permission",
            "com.miui.securitycenter",
            "com.miui.home",
            "com.xiaomi.misettings",
            "com.samsung.android.app.cocktailbarservice",
            "com.samsung.android.honeyboard"
        )
        if (prefixes.any { packageName.startsWith(it) }) return true
        return false
    }

    /**
     * Resolve default launcher package(s) and treat them as allowlisted.
     */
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
     * Strict blocked match: exact package, or known social app family variants only.
     * Never match on inverted startsWith (blocked.startsWith(pkg)) which caused over-matching.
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
        if (packageName in blocked) return true

        // Controlled variants only when user selected a known base app
        for (b in blocked) {
            if (b.isBlank()) continue
            // Child package of an explicitly blocked base (com.foo blocks com.foo.bar)
            if (packageName.startsWith("$b.")) return true
            // Same for the reverse only when lengths make sense (blocked is longer variant)
            if (b.startsWith("$packageName.") && b.count { it == '.' } >= packageName.count { it == '.' }) {
                // e.g. blocked=com.instagram.android, fg=com.instagram — allow match
                return true
            }
        }

        // Family aliases only when the blocked set already contains a member of that family
        fun family(blockedNeedle: String, vararg pkgNeedles: String): Boolean {
            val hasBlocked = blocked.any { it.contains(blockedNeedle, ignoreCase = true) }
            if (!hasBlocked) return false
            return pkgNeedles.any { packageName.contains(it, ignoreCase = true) }
        }
        if (family("instagram", "instagram")) return true
        if (family("tiktok", "tiktok", "musically")) return true
        if (family("youtube", "youtube")) return true
        if (family("facebook", "facebook", "fb.")) return true
        if (family("snapchat", "snapchat")) return true
        if (family("whatsapp", "whatsapp")) return true

        return false
    }
}
