package com.suhood.feature.alarms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

private val Void = Color(0xFF050505)
private val CardBg = Color(0xFF141416)
private val CardBorder = Color(0x22FFFFFF)
private val Silver = Color(0xFFE8E8EC)
private val SilverMuted = Color(0xFF9A9AA0)
private val SilverDim = Color(0xFF6B6B70)
private val BadgeOk = Color(0xFF1B3D2F)
private val BadgeOkText = Color(0xFF7DDBA8)
private val IconTile = Color(0xFF1C1C1E)

/**
 * Alarm Permissions — Liquid Glass hybrid (black / graphite / silver).
 * Reuses [AlarmLockScreenHelper] for status + settings deep-links.
 */
@Composable
fun AlarmPermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cap by remember { mutableStateOf(AlarmLockScreenHelper.snapshot(context)) }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                cap = AlarmLockScreenHelper.snapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val coreOk = cap.notificationsGranted && cap.exactAlarmGranted && cap.fullScreenIntentGranted

    Column(
        Modifier
            .fillMaxSize()
            .background(Void)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 36.dp)
    ) {
        // Top bar
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A1A1C))
                    .border(1.dp, CardBorder, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Silver,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Title + bell
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Alarm\nPermissions",
                    color = Silver,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 40.sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Allow Suhood to access the required\npermissions for alarms and reminders.",
                    color = SilverMuted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
            Box(
                Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF2A2A2E), Color(0xFF141416))
                        )
                    )
                    .border(1.dp, CardBorder, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Alarm,
                    contentDescription = null,
                    tint = Silver,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        // Status summary
        PermissionRowCard(
            icon = Icons.Filled.Check,
            title = "Status",
            subtitle = if (coreOk) {
                "Core alarm permissions look good.\nOn Xiaomi, also set Show on Lock screen\nand AutoStart."
            } else {
                cap.statusMessage
            },
            badge = if (coreOk) "Granted" else "Action needed",
            badgeOk = coreOk,
            showChevron = false,
            onClick = null
        )

        Spacer(Modifier.height(12.dp))

        // Rows from helper (skip NOT_APPLICABLE)
        val iconFor = mapOf(
            "notifications" to Icons.Filled.Notifications,
            "exact_alarm" to Icons.Filled.Schedule,
            "full_screen_intent" to Icons.Filled.Alarm,
            "show_on_lock_screen" to Icons.Filled.Lock,
            "autostart" to Icons.Filled.Schedule,
            "battery" to Icons.Filled.BatteryChargingFull
        )
        // Prefer order matching reference: Notifications, Exact, Show on Lock, Battery
        val preferred = listOf(
            "notifications", "exact_alarm", "show_on_lock_screen", "battery",
            "full_screen_intent", "autostart"
        )
        val ordered = preferred.mapNotNull { id -> cap.rows.find { it.id == id } } +
            cap.rows.filter { it.id !in preferred }

        ordered.forEach { row ->
            if (row.status == AlarmLockScreenHelper.GrantStatus.NOT_APPLICABLE) return@forEach
            val ok = row.status == AlarmLockScreenHelper.GrantStatus.ALLOWED
            val badge = when (row.status) {
                AlarmLockScreenHelper.GrantStatus.ALLOWED -> "Allowed"
                AlarmLockScreenHelper.GrantStatus.NOT_ALLOWED -> "Not allowed"
                AlarmLockScreenHelper.GrantStatus.NEEDS_MANUAL_CHECK -> "Open Settings"
                else -> row.statusLabel
            }
            PermissionRowCard(
                icon = iconFor[row.id] ?: Icons.Filled.Alarm,
                title = row.title,
                subtitle = row.reason.lineSequence().firstOrNull()?.take(60)
                    ?: row.reason.take(60),
                badge = badge,
                badgeOk = ok,
                showChevron = true,
                onClick = { row.open(context) }
            )
            Spacer(Modifier.height(12.dp))
        }

        // Need help
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(CardBg)
                .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                .clickable {
                    // Open app details as general help
                    AlarmLockScreenHelper.openAppDetails(context)
                }
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Lightbulb,
                contentDescription = null,
                tint = SilverMuted,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Need Help?", color = Silver, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(
                    "Make sure all permissions are enabled\nfor smooth alarm experience.",
                    color = SilverDim,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = SilverDim
            )
        }
    }
}

@Composable
private fun PermissionRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    badgeOk: Boolean,
    showChevron: Boolean,
    onClick: (() -> Unit)?
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardBg)
            .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(IconTile),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Silver, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Silver, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = SilverDim, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(if (badgeOk) BadgeOk else Color(0xFF2A2A2E))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            if (badgeOk) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(BadgeOkText)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                badge,
                color = if (badgeOk) BadgeOkText else SilverMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            if (showChevron && !badgeOk) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = SilverDim,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
