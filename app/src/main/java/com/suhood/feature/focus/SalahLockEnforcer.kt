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
        if (blockedPkg.isBlank()) return
        if (BlockingPackageRules.isSafeSystemPackage(app, blockedPkg, app.packageName)) return
        if (!matchesBlocked(app, blockedPkg, snap.blockedPackages)) return
        // Allow re-show after short suppress only if user opened a blocked app again
        if (SalahLockOverlay.isSuppressed() && SalahLockActivity.isAlive()) return

        if (SalahLockActivity.isAlive()) return
        if (blockedPkg == lastPkg && now - lastEnforceMs < 900L) return
        lastPkg = blockedPkg
        lastEnforceMs = now

        android.util.Log.d(
            "SuhoodBlockingDebug",
            "enforce blockedFg=$blockedPkg packages=${snap.blockedPackages.size}"
        )

        val prayer = prayerName.ifBlank { snap.prayerName }

        // 1) Interactive Activity (primary)
        main.post { launchLockActivity(app, blockedPkg, prayer) }

        // 2) Full-screen intent notification as reliable fallback on OEM background limits
        main.post { postFullScreenLock(app, blockedPkg, prayer) }

        // 3) Leave blocked app after activity has a chance to start
        main.postDelayed({
            runCatching { FocusAccessibilityService.requestHomeFromBlocked(app) }
        }, 250L)

        // 4) Re-assert Activity after HOME
        main.postDelayed({
            if (SalahLockActivity.isAlive()) return@postDelayed
            val stillActive = SalahLockLogic.isActive(
                SalahLockStore.get(app).reconcileNow(System.currentTimeMillis()),
                System.currentTimeMillis()
            )
            if (!stillActive) return@postDelayed
            launchLockActivity(app, blockedPkg, prayer)
        }, 550L)

        // 5) Overlay last resort when Activity still missing and FG still blocked
        main.postDelayed({
            if (SalahLockActivity.isAlive()) return@postDelayed
            if (SalahLockOverlay.isSuppressed()) return@postDelayed
            val still = AppBlockHelper.isBlockedAppForeground(app, snap.blockedPackages)
                ?: return@postDelayed
            if (BlockingPackageRules.isSafeSystemPackage(app, still, app.packageName)) return@postDelayed
            android.util.Log.d("SuhoodBlockingDebug", "enforce overlay fallback still=$still")
            if (AppBlockHelper.canDrawOverlays(app)) {
                SalahLockOverlay.showFromContext(app)
            }
            // Accessibility overlay path
            // Accessibility-attached overlay is preferred when service is connected
            runCatching {
                val svcPkg = FocusAccessibilityService.currentForegroundPackage()
                // showFromContext uses TYPE_APPLICATION_OVERLAY; a11y path via onSalahLockActivated
                FocusAccessibilityService.onSalahLockActivated(app, prayer)
            }
        }, 900L)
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
