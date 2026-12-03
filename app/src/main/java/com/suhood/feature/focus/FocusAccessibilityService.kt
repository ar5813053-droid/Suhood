package com.suhood.feature.focus

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * Detects blocked apps during Salah lock / Focus.
 * Shows lock via TYPE_ACCESSIBILITY_OVERLAY (reliable over Instagram).
 * Does not spam notifications on every open.
 */
class FocusAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var lastActionMs = 0L
    private var lastPkg = ""

    private val pollWhileFocusGate = object : Runnable {
        override fun run() {
            val challenge = FocusChallengeStore.get(applicationContext)
            if (!challenge.isFeatureEnabled()) return
            if (challenge.hasActivePass()) {
                FocusChallengeOverlay.hide(this@FocusAccessibilityService)
                handler.postDelayed(this, 1_200L)
                return
            }
            val now = System.currentTimeMillis()
            if (SalahLockLogic.isActive(SalahLockStore.get(applicationContext).reconcileNow(now), now)) {
                // Salah lock owns the UX — do not launch Focus Challenge
                handler.postDelayed(this, 1_200L)
                return
            }
            if (FocusChallengeActivity.isAlive()) {
                handler.postDelayed(this, 1_200L)
                return
            }
            if (FocusChallengeOverlay.isSuppressed()) {
                handler.postDelayed(this, 1_200L)
                return
            }
            val fg = rootInActiveWindow?.packageName?.toString()
            if (fg.isNullOrBlank()) {
                handler.postDelayed(this, 1_200L)
                return
            }
            if (BlockingPackageRules.isSafeSystemPackage(applicationContext, fg, packageName)) {
                handler.postDelayed(this, 1_200L)
                return
            }
            val blocked = FocusSessionController.get(applicationContext).getBlockedApps()
            val isBlocked = BlockingPackageRules.matchesBlockedStrict(
                fg, blocked, packageName, applicationContext
            )
            if (!isBlocked) {
                handler.postDelayed(this, 1_200L)
                return
            }
            android.util.Log.d("SuhoodBlockingDebug", "focusGate legitimate blockedFg=$fg")
            if (challenge.canOfferChallenge()) {
                runCatching {
                    startActivity(
                        Intent(this@FocusAccessibilityService, FocusChallengeActivity::class.java).apply {
                            addFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                            )
                            putExtra(FocusChallengeActivity.EXTRA_PACKAGE, fg)
                        }
                    )
                }
            }
            handler.postDelayed(this, 1_200L)
        }
    }

    private val pollWhileLocked = object : Runnable {
        override fun run() {
            val store = SalahLockStore.get(applicationContext)
            val now = System.currentTimeMillis()
            val snap = store.reconcileNow(now)
            if (!SalahLockLogic.isActive(snap, now)) {
                SalahLockOverlay.hide(this@FocusAccessibilityService)
                handler.postDelayed(this, 1_500L)
                return
            }
            // Already showing interactive lock — do not re-fire
            if (SalahLockActivity.isAlive()) {
                handler.postDelayed(this, 800L)
                return
            }
            if (SalahLockOverlay.isSuppressed()) {
                handler.postDelayed(this, 800L)
                return
            }
            SalahLockMonitorService.start(applicationContext)
            val fg = rootInActiveWindow?.packageName?.toString()
            if (fg.isNullOrBlank()) {
                handler.postDelayed(this, 800L)
                return
            }
            if (BlockingPackageRules.isSafeSystemPackage(applicationContext, fg, packageName)) {
                handler.postDelayed(this, 800L)
                return
            }
            if (SalahLockLogic.shouldBlockPackage(snap, now, fg, packageName)) {
                android.util.Log.d("SuhoodBlockingDebug", "pollWhileLocked blockedFg=$fg")
                enforceLock(fg, snap.prayerName)
            }
            handler.postDelayed(this, 800L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        // Always arm lock poller — lock may activate while process was dead / not in Recents
        handler.removeCallbacks(pollWhileLocked)
        handler.post(pollWhileLocked)
        handler.removeCallbacks(pollWhileFocusGate)
        handler.post(pollWhileFocusGate)
        val now = System.currentTimeMillis()
        val snap = SalahLockStore.get(applicationContext).reconcileNow(now)
        if (SalahLockLogic.isActive(snap, now)) {
            SalahLockMonitorService.start(applicationContext)
            val fg = rootInActiveWindow?.packageName?.toString()
            if (fg != null && SalahLockLogic.shouldBlockPackage(snap, now, fg, packageName)) {
                enforceLock(fg, snap.prayerName)
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(pollWhileLocked)
        handler.removeCallbacks(pollWhileFocusGate)
        SalahLockOverlay.hide(this)
        FocusChallengeOverlay.hide(this)
        if (instanceRef?.get() === this) instanceRef = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val type = event.eventType
        // Prefer window-state changes for launches; content-changed is extremely noisy
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) return

        val pkg = event.packageName?.toString()
            ?: rootInActiveWindow?.packageName?.toString()
            ?: return
        if (pkg.isBlank()) return
        if (BlockingPackageRules.isSafeSystemPackage(applicationContext, pkg, packageName)) return

        val now = System.currentTimeMillis()
        val salahSnap = SalahLockStore.get(applicationContext).reconcileNow(now)

        if (SalahLockLogic.isActive(salahSnap, now)) {
            if (SalahLockActivity.isAlive()) return
            if (SalahLockOverlay.isSuppressed()) return
            handler.removeCallbacks(pollWhileLocked)
            handler.post(pollWhileLocked)
            if (SalahLockLogic.shouldBlockPackage(salahSnap, now, pkg, packageName)) {
                android.util.Log.d("SuhoodBlockingDebug", "a11yEvent salah blocked=$pkg")
                enforceLock(pkg, salahSnap.prayerName)
            }
            return
        } else {
            SalahLockOverlay.hide(this)
        }

        // Focus gate — only explicit blocked packages
        val blocked = FocusSessionController.get(applicationContext).getBlockedApps()
        if (blocked.isEmpty()) return
        val isBlocked = BlockingPackageRules.matchesBlockedStrict(
            pkg, blocked, packageName, applicationContext
        )
        if (!isBlocked) return
        if (FocusChallengeActivity.isAlive()) return
        if (FocusChallengeOverlay.isSuppressed()) return
        if (pkg == lastPkg && now - lastActionMs < 1_200L) return
        lastPkg = pkg
        lastActionMs = now

        val challenge = FocusChallengeStore.get(applicationContext)
        if (!challenge.isFeatureEnabled()) return
        if (challenge.hasActivePass()) return

        handler.removeCallbacks(pollWhileFocusGate)
        handler.post(pollWhileFocusGate)

        FocusChallengeOverlay.hide(this)
        android.util.Log.d("SuhoodBlockingDebug", "a11yEvent focus blocked=$pkg")

        if (challenge.canOfferChallenge()) {
            runCatching {
                startActivity(
                    Intent(this, FocusChallengeActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                        )
                        putExtra(FocusChallengeActivity.EXTRA_PACKAGE, pkg)
                    }
                )
            }
        } else {
            runCatching {
                startActivity(
                    Intent(this, FocusBlockActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )
                        putExtra(FocusBlockActivity.EXTRA_PACKAGE, pkg)
                    }
                )
            }
        }
    }

    override fun onInterrupt() {}

    /**
     * Primary interactive surface is [SalahLockActivity] (real touch on MIUI/lock screen).
     * WindowManager overlays are not used as the interactive UI — they paint on Xiaomi
     * but often never deliver MotionEvents, trapping users on dead buttons.
     */
    private fun enforceLock(pkg: String, prayer: String) {
        val now = System.currentTimeMillis()
        if (SalahLockActivity.isAlive()) return
        if (pkg.isBlank() || BlockingPackageRules.isSafeSystemPackage(applicationContext, pkg, packageName)) {
            return
        }
        val snap = SalahLockStore.get(applicationContext).reconcileNow(now)
        if (!SalahLockLogic.shouldBlockPackage(snap, now, pkg, packageName)) return
        if (pkg == lastPkg && now - lastActionMs < 900L) return
        lastPkg = pkg
        lastActionMs = now

        android.util.Log.d("SuhoodBlockingDebug", "a11y enforceLock pkg=$pkg")

        // Clear non-interactive surfaces first
        FocusChallengeOverlay.hide(this)

        // 1) Launch interactive lock Activity immediately
        runCatching {
            startActivity(
                Intent(this, SalahLockActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                            Intent.FLAG_ACTIVITY_NO_USER_ACTION
                    )
                    putExtra(SalahLockActivity.EXTRA_PACKAGE, pkg)
                    putExtra(SalahLockActivity.EXTRA_PRAYER, prayer)
                }
            )
        }

        // 2) HOME after short delay so Activity can attach
        handler.postDelayed({
            runCatching { performGlobalAction(GLOBAL_ACTION_HOME) }
        }, 200L)

        // 3) Re-assert Activity if still not up and FG still blocked
        handler.postDelayed({
            if (SalahLockActivity.isAlive()) return@postDelayed
            val fg = rootInActiveWindow?.packageName?.toString()
            if (fg.isNullOrBlank()) {
                // Still try activity — user may be mid-transition
                runCatching {
                    startActivity(
                        Intent(this, SalahLockActivity::class.java).apply {
                            addFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                            )
                            putExtra(SalahLockActivity.EXTRA_PACKAGE, pkg)
                            putExtra(SalahLockActivity.EXTRA_PRAYER, prayer)
                        }
                    )
                }
                return@postDelayed
            }
            if (BlockingPackageRules.isSafeSystemPackage(applicationContext, fg, packageName)) {
                // On launcher — still show lock UI during active Salah so user sees countdown
                if (SalahLockLogic.isActive(
                        SalahLockStore.get(applicationContext).reconcileNow(System.currentTimeMillis()),
                        System.currentTimeMillis()
                    )
                ) {
                    runCatching {
                        startActivity(
                            Intent(this, SalahLockActivity::class.java).apply {
                                addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                                )
                                putExtra(SalahLockActivity.EXTRA_PACKAGE, pkg)
                                putExtra(SalahLockActivity.EXTRA_PRAYER, prayer)
                            }
                        )
                    }
                }
                return@postDelayed
            }
            val s2 = SalahLockStore.get(applicationContext).reconcileNow(System.currentTimeMillis())
            if (SalahLockLogic.shouldBlockPackage(s2, System.currentTimeMillis(), fg, packageName) ||
                SalahLockLogic.isActive(s2, System.currentTimeMillis())
            ) {
                runCatching {
                    startActivity(
                        Intent(this, SalahLockActivity::class.java).apply {
                            addFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                            )
                            putExtra(SalahLockActivity.EXTRA_PACKAGE, fg)
                            putExtra(SalahLockActivity.EXTRA_PRAYER, prayer)
                        }
                    )
                }
                // Overlay if activity still fails
                handler.postDelayed({
                    if (!SalahLockActivity.isAlive() && !SalahLockOverlay.isSuppressed()) {
                        SalahLockOverlay.show(this@FocusAccessibilityService)
                    }
                }, 400L)
            }
        }, 500L)

        handler.removeCallbacks(pollWhileLocked)
        handler.postDelayed(pollWhileLocked, 700L)
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<FocusAccessibilityService>? = null

        fun currentForegroundPackage(): String? {
            return try {
                instanceRef?.get()?.rootInActiveWindow?.packageName?.toString()
            } catch (_: Exception) {
                null
            }
        }

        fun isEnabled(context: android.content.Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val needle = FocusAccessibilityService::class.java.name
            return enabled.split(':').any { part ->
                part.contains(needle, ignoreCase = true) ||
                    part.endsWith("/${FocusAccessibilityService::class.java.simpleName}", ignoreCase = true)
            }
        }

        fun openSettings(context: android.content.Context) {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }

        /**
         * Arm monitoring when Salah lock becomes active.
         * Does NOT show UI unless the current foreground package is explicitly blocked.
         */
        fun onSalahLockActivated(context: android.content.Context, prayer: String) {
            val svc = instanceRef?.get()
            val now = System.currentTimeMillis()
            val snap = SalahLockStore.get(context).reconcileNow(now)
            if (!SalahLockLogic.isActive(snap, now)) return
            SalahLockMonitorService.start(context.applicationContext)
            if (svc == null) {
                // No a11y process — only enforce if UsageStats says a blocked app is FG
                val blockedFg = AppBlockHelper.isBlockedAppForeground(
                    context.applicationContext, snap.blockedPackages
                )
                if (blockedFg != null) {
                    SalahLockEnforcer.enforce(
                        context.applicationContext,
                        blockedFg,
                        prayer.ifBlank { snap.prayerName }
                    )
                }
                return
            }
            svc.handler.removeCallbacks(svc.pollWhileLocked)
            svc.handler.post(svc.pollWhileLocked)
            val fg = svc.rootInActiveWindow?.packageName?.toString()
            if (fg != null &&
                !BlockingPackageRules.isSafeSystemPackage(context, fg, context.packageName) &&
                SalahLockLogic.shouldBlockPackage(snap, now, fg, context.packageName)
            ) {
                android.util.Log.d("SuhoodBlockingDebug", "onSalahLockActivated blockedFg=$fg")
                svc.enforceLock(fg, prayer.ifBlank { snap.prayerName })
            }
            // Intentionally no UI when FG is launcher / unknown / unblocked
        }

        /** HOME only — never show lock UI without a verified blocked package. */
        fun requestHomeFromBlocked(context: android.content.Context) {
            val svc = instanceRef?.get() ?: return
            svc.handler.post {
                runCatching { svc.performGlobalAction(GLOBAL_ACTION_HOME) }
            }
        }
    }
}
