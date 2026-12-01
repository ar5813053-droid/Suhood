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
        if (pkg.isBlank() || pkg == selfPkg) return false
        if (pkg in blocked) return true
        return blocked.any { b ->
            b.isNotBlank() && (
                pkg == b ||
                    pkg.startsWith("$b.") ||
                    b.startsWith("$pkg.") ||
                    (b.contains("instagram") && pkg.contains("instagram")) ||
                    (b.contains("tiktok") && (pkg.contains("tiktok") || pkg.contains("musically"))) ||
                    (b.contains("youtube") && pkg.contains("youtube")) ||
                    (b.contains("facebook") && pkg.contains("facebook")) ||
                    (b.contains("snapchat") && pkg.contains("snapchat")) ||
                    (b.contains("whatsapp") && pkg.contains("whatsapp"))
                )
        }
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
     * Overlay is the primary block UI. Notification is last-resort only
     * (inside [launchLockActivity] onFailure).
     */
    fun enforce(context: Context, blockedPkg: String, prayerName: String) {
        val app = context.applicationContext
        val now = System.currentTimeMillis()
        val snap = SalahLockStore.get(app).reconcileNow(now)
        if (!SalahLockLogic.isActive(snap, now)) return
        if (!matchesBlocked(blockedPkg, snap.blockedPackages, app.packageName)) return

        // Rate-limit only while the real overlay is actually on screen.
        if (blockedPkg == lastPkg && now - lastEnforceMs < 450L && SalahLockOverlay.isShowing()) return
        lastPkg = blockedPkg
        lastEnforceMs = now

        val prayer = prayerName.ifBlank { snap.prayerName }

        // Path A — Accessibility-connected overlay (TYPE_ACCESSIBILITY_OVERLAY)
        main.post {
            runCatching {
                FocusAccessibilityService.onSalahLockActivated(app, prayer)
            }
        }

        // Path B — Display-over-apps if overlay not attached yet.
        // isEnabled() can be true while the service process is dead.
        main.post {
            if (!SalahLockOverlay.isShowing()
                && !SalahLockOverlay.isSuppressed()
                && AppBlockHelper.canDrawOverlays(app)
            ) {
                SalahLockOverlay.showFromContext(app)
            }
        }

        // Path C — lock activity (best when called from a foreground service)
        main.post { launchLockActivity(app, blockedPkg, prayer) }

        // Path D — retry APPLICATION_OVERLAY shortly after; handles race where
        // Path A/B ran before the previous detached window was cleared.
        main.postDelayed({
            if (!SalahLockOverlay.isShowing()
                && !SalahLockOverlay.isSuppressed()
                && AppBlockHelper.canDrawOverlays(app)
            ) {
                SalahLockOverlay.showFromContext(app)
            }
        }, 350L)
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
