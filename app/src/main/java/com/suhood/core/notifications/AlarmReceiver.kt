package com.suhood.core.notifications

import android.Manifest
import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.suhood.app.SuhoodApplication
import com.suhood.feature.alarms.AlarmRingActivity

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Suhood alarm"
        val alarmId = intent.getStringExtra(EXTRA_ALARM_ID) ?: "alarm"
        val soundUri = intent.getStringExtra(AlarmRingActivity.EXTRA_SOUND_URI).orEmpty()
        val challenge = intent.getStringExtra(AlarmRingActivity.EXTRA_CHALLENGE) ?: "NONE"
        val difficulty = intent.getIntExtra(AlarmRingActivity.EXTRA_DIFFICULTY, 1)

        val ringIntent = Intent(context, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(EXTRA_LABEL, label)
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmRingActivity.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmRingActivity.EXTRA_CHALLENGE, challenge)
            putExtra(AlarmRingActivity.EXTRA_DIFFICULTY, difficulty)
        }
        val fullScreen = PendingIntent.getActivity(
            context,
            alarmId.hashCode(),
            ringIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // High-importance alarm channel is silent; AlarmRingActivity plays the selected track once.
        val notification = NotificationCompat.Builder(context, SuhoodApplication.CHANNEL_ALARM)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(label)
            .setContentText("Alarm ringing — open to dismiss")
            .setContentIntent(fullScreen)
            .setFullScreenIntent(fullScreen, true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(false)
            .setOngoing(true)
            .setSilent(true)
            .build()

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            == PackageManager.PERMISSION_GRANTED
            || Build.VERSION.SDK_INT < 33
        ) {
            NotificationManagerCompat.from(context).notify(alarmId.hashCode(), notification)
        }

        // Wake screen briefly so full-screen alarm can appear without unlock / notification tap
        runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            val wl = pm.newWakeLock(
                PowerManager.FULL_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE,
                "suhood:alarm"
            )
            wl.acquire(15_000L)
        }
        // Direct activity start when allowed; FSI notification is the compliant fallback
        runCatching {
            if (Build.VERSION.SDK_INT >= 34) {
                val opts = ActivityOptions.makeBasic()
                @Suppress("MissingPermission")
                opts.setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                context.startActivity(ringIntent, opts.toBundle())
            } else {
                context.startActivity(ringIntent)
            }
        }
    }

    companion object {
        const val EXTRA_LABEL = "label"
        const val EXTRA_ALARM_ID = "alarm_id"
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == Intent.ACTION_TIME_CHANGED
        ) {
            runCatching { AlarmScheduler.rescheduleAll(context) }
            runCatching { com.suhood.core.prayer.SalahReminderScheduler.rescheduleAll(context) }
            runCatching { com.suhood.core.prayer.FajrAutoScheduler.reschedule(context) }
            runCatching {
                val store = com.suhood.feature.focus.SalahLockStore.get(context)
                val snap = store.reconcileNow()
                if (com.suhood.feature.focus.SalahLockLogic.isActive(snap, System.currentTimeMillis())) {
                    com.suhood.feature.focus.SalahLockWatchdog.schedule(context, snap.expiryWallMs)
                    com.suhood.feature.focus.SalahLockMonitorService.start(context)
                }
            }
            runCatching { QuranReminderScheduler.rescheduleFromPrefs(context) }
            runCatching { com.suhood.widgets.WidgetBridge.refreshAll(context) }
            runCatching { com.suhood.widgets.WidgetBridge.scheduleNextPrayerRefresh(context) }
        }
    }
}
