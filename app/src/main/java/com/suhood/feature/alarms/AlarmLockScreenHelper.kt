package com.suhood.feature.alarms

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/**
 * Honest checks + settings deep-links for lock-screen alarm reliability.
 * OEM autostart / "Show on Lock screen" cannot be verified via public APIs —
 * those items stay [OemStatus.NEEDS_MANUAL_CHECK] and never claim "granted".
 */
object AlarmLockScreenHelper {

    enum class GrantStatus {
        ALLOWED,
        NOT_ALLOWED,
        /** No public API to verify (Xiaomi Show on Lock screen, Autostart). */
        NEEDS_MANUAL_CHECK,
        NOT_APPLICABLE
    }

    data class PermissionRow(
        val id: String,
        val title: String,
        val reason: String,
        val status: GrantStatus,
        val statusLabel: String,
        val actionLabel: String,
        val open: (Context) -> Unit
    )

    data class AlarmCapability(
        val notificationsGranted: Boolean,
        val exactAlarmGranted: Boolean,
        val fullScreenIntentGranted: Boolean,
        val batteryOptimizationExempt: Boolean,
        val isXiaomiFamily: Boolean,
        val statusMessage: String,
        val rows: List<PermissionRow>
    )

    fun snapshot(context: Context): AlarmCapability {
        val notif = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val exact = canScheduleExactAlarms(context)
        val fsi = canUseFullScreenIntent(context)
        val battery = isIgnoringBatteryOptimizations(context)
        val xiaomi = isXiaomiFamily()
        val msg = when {
            notif && exact && fsi ->
                "Core alarm permissions look good. On Xiaomi, also set Show on Lock screen and Autostart."
            !notif ->
                "Notifications are off — alarm alerts may not appear."
            !exact ->
                "Exact alarms are restricted — alarms may fire late."
            !fsi ->
                "Full-screen intent is restricted — alarm may stay as a notification on the lock screen."
            else ->
                "Review battery and OEM background settings so alarms can wake the screen."
        }

        val rows = buildList {
            add(
                PermissionRow(
                    id = "notifications",
                    title = "Notifications",
                    reason = "Required so the alarm alert can appear and use a full-screen intent.",
                    status = if (notif) GrantStatus.ALLOWED else GrantStatus.NOT_ALLOWED,
                    statusLabel = if (notif) "Allowed" else "Not allowed",
                    actionLabel = if (notif) "Open settings" else "Allow notifications",
                    open = { openNotificationSettings(it) }
                )
            )
            add(
                PermissionRow(
                    id = "exact_alarm",
                    title = "Exact alarms",
                    reason = "Lets Suhood ring at the exact time you set (Android 12+).",
                    status = when {
                        Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> GrantStatus.NOT_APPLICABLE
                        exact -> GrantStatus.ALLOWED
                        else -> GrantStatus.NOT_ALLOWED
                    },
                    statusLabel = when {
                        Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> "Not required"
                        exact -> "Allowed"
                        else -> "Not allowed"
                    },
                    actionLabel = "Allow exact alarms",
                    open = { openExactAlarmSettings(it) }
                )
            )
            add(
                PermissionRow(
                    id = "full_screen_intent",
                    title = "Full-screen intent",
                    reason = "Shows the alarm UI over the lock screen without opening Suhood manually (Android 14+).",
                    status = when {
                        Build.VERSION.SDK_INT < 34 -> GrantStatus.NOT_APPLICABLE
                        fsi -> GrantStatus.ALLOWED
                        else -> GrantStatus.NOT_ALLOWED
                    },
                    statusLabel = when {
                        Build.VERSION.SDK_INT < 34 -> "Not required on this Android"
                        fsi -> "Allowed"
                        else -> "Not allowed"
                    },
                    actionLabel = "Allow full-screen alarms",
                    open = { openFullScreenIntentSettings(it) }
                )
            )
            add(
                PermissionRow(
                    id = "show_on_lock_screen",
                    title = "Show on Lock screen",
                    reason = if (xiaomi)
                        "Xiaomi / MIUI: Settings → Apps → Suhood → Other permissions → Show on Lock screen → Always allow."
                    else
                        "Some OEMs need an extra “display over lock screen” or “show on lock screen” toggle for alarms.",
                    status = GrantStatus.NEEDS_MANUAL_CHECK,
                    statusLabel = "Needs manual check",
                    actionLabel = "Open lock-screen settings",
                    open = { openOemLockScreenShowSettings(it) }
                )
            )
            add(
                PermissionRow(
                    id = "autostart",
                    title = "Background autostart",
                    reason = if (xiaomi)
                        "Xiaomi / MIUI: Settings → Apps → Permissions → Autostart → enable Suhood so alarms fire after reboot or when the app is killed."
                    else
                        "OEM autostart / startup manager keeps scheduled alarms reliable when the app is not running.",
                    status = GrantStatus.NEEDS_MANUAL_CHECK,
                    statusLabel = "Needs manual check",
                    actionLabel = "Open autostart settings",
                    open = { openOemAutostartSettings(it) }
                )
            )
            add(
                PermissionRow(
                    id = "battery",
                    title = "Battery optimization",
                    reason = "Exempt Suhood so the system does not delay alarm wakeups.",
                    status = if (battery) GrantStatus.ALLOWED else GrantStatus.NOT_ALLOWED,
                    statusLabel = if (battery) "Allowed (unrestricted)" else "Optimized (may delay)",
                    actionLabel = "Open battery settings",
                    open = { openBatteryOptimizationSettings(it) }
                )
            )
        }

        return AlarmCapability(notif, exact, fsi, battery, xiaomi, msg, rows)
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } catch (_: Exception) {
            false
        }
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 34) return true
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.canUseFullScreenIntent()
        } catch (_: Exception) {
            false
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } catch (_: Exception) {
            false
        }
    }

    fun isXiaomiFamily(): Boolean {
        val m = Build.MANUFACTURER.lowercase()
        val b = Build.BRAND.lowercase()
        return listOf("xiaomi", "redmi", "poco", "blackshark").any { m.contains(it) || b.contains(it) }
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= 26) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
        startSafe(context, intent)
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            if (!startSafe(context, intent)) openAppDetails(context)
        } else {
            openAppDetails(context)
        }
    }

    fun openFullScreenIntentSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= 34) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            if (!startSafe(context, intent)) openAppDetails(context)
        } else {
            openAppDetails(context)
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        if (!startSafe(context, intent)) {
            startSafe(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    fun openAppDetails(context: Context) {
        startSafe(
            context,
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        )
    }

    /**
     * Xiaomi Autostart list + common OEM startup managers. Falls back to app details.
     */
    fun openOemAutostartSettings(context: Context): Boolean {
        val pkg = context.packageName
        val candidates = listOf(
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            ),
            Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT),
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.powercenter.PowerSettings"
                )
            ),
            // HyperOS / newer MIUI app permission editor
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                putExtra("extra_pkgname", pkg)
                setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity"
                )
            },
            Intent().setComponent(
                ComponentName(
                    "com.huawei.systemmanager",
                    "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.huawei.systemmanager",
                    "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.coloros.safecenter",
                    "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.oplus.safecenter",
                    "com.oplus.safecenter.permission.startup.StartupAppListActivity"
                )
            ),
            Intent().setComponent(
                ComponentName(
                    "com.samsung.android.lool",
                    "com.samsung.android.sm.ui.battery.BatteryActivity"
                )
            )
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (isResolvable(context, intent) && startSafe(context, intent)) return true
        }
        openAppDetails(context)
        return false
    }

    /**
     * Xiaomi “Show on Lock screen” lives under Other permissions / App permissions.
     * There is no public read API — always treat as manual check.
     */
    fun openOemLockScreenShowSettings(context: Context): Boolean {
        val pkg = context.packageName
        val candidates = listOf(
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                putExtra("extra_pkgname", pkg)
                setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity"
                )
            },
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                putExtra("extra_pkgname", pkg)
                setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.permissions.AppPermissionsEditorActivity"
                )
            },
            Intent().setComponent(
                ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity"
                )
            ).putExtra("extra_pkgname", pkg),
            // Some HyperOS builds
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$pkg")
            }
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (isResolvable(context, intent) && startSafe(context, intent)) return true
        }
        openAppDetails(context)
        return false
    }

    private fun isResolvable(context: Context, intent: Intent): Boolean {
        return try {
            context.packageManager.queryIntentActivities(
                intent,
                PackageManager.MATCH_DEFAULT_ONLY
            ).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    private fun startSafe(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
