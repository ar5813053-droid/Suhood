package com.suhood.feature.focus

import android.app.ActivityOptions
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.suhood.app.SuhoodApplication

/**
 * Force-exit blocked apps during an active Salah lock and show the lock screen.
 *
 * Paths (in order):
 * 1. Launch [SalahLockActivity] (best from foreground service)
 * 2. Accessibility overlay + GLOBAL_ACTION_HOME
 * 3. Full-screen intent notification (when activity start is blocked)
 */
object SalahLockEnforcer {

    private val main = Handler(Looper.getMainLooper())
    @Volatile private var lastEnforceMs = 0L
    @Volatile private var lastPkg = ""

    fun matchesBlocked(pkg: String, blocked: Set<String>, selfPkg: String): Boolean {
        return BlockingPackageRules.matchesBlockedStrict(pkg, blocked, selfPkg, context = null)
    }

    fun matchesBlocked(context: Context, pkg: String, blocked: Set<String>): Boolean {
        return BlockingPackageRules.matchesBlockedStrict(pkg, blocked, context.packageName, context)
    }

    fun launchLockActivity(context: Context, blockedPkg: String, prayerName: String) {
        val app = context.applicationContext
        val intent = Intent(app, SalahLockActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
            )
            putExtra(SalahLockActivity.EXTRA_PACKAGE, blockedPkg)
            putExtra(SalahLockActivity.EXTRA_PRAYER, prayerName)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= 34) {
                val opts = ActivityOptions.makeBasic()
                @Suppress("MissingPermission")
                opts.setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                app.startActivity(intent, opts.toBundle())
            } else {
                app.startActivity(intent)
            }
        }.onFailure {
            // Fallback: full-screen intent notification
            postFullScreenLock(app, blockedPkg, prayerName)
        }
    }

    private fun postFullScreenLock(app: Context, blockedPkg: String, prayerName: String) {
        val intent = Intent(app, SalahLockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(SalahLockActivity.EXTRA_PACKAGE, blockedPkg)
            putExtra(SalahLockActivity.EXTRA_PRAYER, prayerName)
        }
        val pi = PendingIntent.getActivity(
            app,
            0x51A10 + (blockedPkg.hashCode() and 0xFF),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(app, SuhoodApplication.CHANNEL_SALAH_LOCK)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("${prayerName.ifBlank { "Salah" }} — App locked")
            .setContentText("Return to Allah. Tap if lock screen did not open.")
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(app).notify(0x51A100 + (blockedPkg.hashCode() and 0xFF), n)
        }
    }

    /**
     * Call when a blocked package is in the foreground during an active lock.
     *
     * Interactive UI is [SalahLockActivity] (receives real touch on lock screen / MIUI).
     * WindowManager overlays are a last-resort visual only — on Xiaomi they often paint
     * but do not deliver taps, trapping users if used as the primary surface.
     */
    fun enforce(context: Context, blockedPkg: String, prayerName: String) {
        val app = context.applicationContext
        val now = System.currentTimeMillis()
        val snap = SalahLockStore.get(app).reconcileNow(now)
        if (!SalahLockLogic.isActive(snap, now)) return
        // Never enforce on blank / allowlisted / non-blocked packages
        if (blockedPkg.isBlank()) return
        if (BlockingPackageRules.isSafeSystemPackage(app, blockedPkg, app.packageName)) return
        if (!matchesBlocked(app, blockedPkg, snap.blockedPackages)) return
        if (SalahLockOverlay.isSuppressed()) return

        // Rate-limit: activity already showing OR recent enforce for same package
        if (SalahLockActivity.isAlive()) return
        if (blockedPkg == lastPkg && now - lastEnforceMs < 1_200L) return
        lastPkg = blockedPkg
        lastEnforceMs = now

        android.util.Log.d(
            "SuhoodBlockingDebug",
            "enforce legitimate blockedFg=$blockedPkg prayer=${prayerName.ifBlank { snap.prayerName }}"
        )

        val prayer = prayerName.ifBlank { snap.prayerName }

        main.post {
            SalahLockOverlay.hideFromContext(app)
            FocusChallengeOverlay.hideFromContext(app)
        }

        // Primary interactive surface
        main.post { launchLockActivity(app, blockedPkg, prayer) }

        // Nudge out of blocked app (does NOT show UI when FG is not blocked)
        main.post {
            runCatching {
                FocusAccessibilityService.requestHomeFromBlocked(app)
            }
        }

        // Do NOT paint overlay just because activity is slow — that caused false traps on home.
        // Overlay only if FG is still the same blocked package after a delay and activity missing.
        main.postDelayed({
            if (SalahLockOverlay.isSuppressed()) return@postDelayed
            if (SalahLockActivity.isAlive()) return@postDelayed
            val still = AppBlockHelper.isBlockedAppForeground(app, snap.blockedPackages)
            if (still == null) return@postDelayed
            if (BlockingPackageRules.isSafeSystemPackage(app, still, app.packageName)) return@postDelayed
            if (AppBlockHelper.canDrawOverlays(app)) {
                SalahLockOverlay.showFromContext(app)
            }
        }, 800L)
    }

    /** On Salah start: arm monitor and kick out if already inside a blocked app. */
    fun onLockActivated(context: Context, prayerName: String) {
        val app = context.applicationContext
        val now = System.currentTimeMillis()
        val snap = SalahLockStore.get(app).reconcileNow(now)
        if (!SalahLockLogic.isActive(snap, now)) return

        SalahLockMonitorService.start(app)

        // Prefer Accessibility package (instant) then UsageStats
        val fgA11y = FocusAccessibilityService.currentForegroundPackage()
        val fgUsage = AppBlockHelper.foregroundPackage(app)
        val fg = when {
            fgA11y != null && matchesBlocked(fgA11y, snap.blockedPackages, app.packageName) -> fgA11y
            fgUsage != null && matchesBlocked(fgUsage, snap.blockedPackages, app.packageName) -> fgUsage
            fgA11y != null -> fgA11y
            else -> fgUsage
        }

        if (fg != null && matchesBlocked(fg, snap.blockedPackages, app.packageName)) {
            enforce(app, fg, prayerName.ifBlank { snap.prayerName })
        } else {
            // Still arm Accessibility poll for the next open
            runCatching {
                FocusAccessibilityService.onSalahLockActivated(app, prayerName)
            }
        }
    }
}
