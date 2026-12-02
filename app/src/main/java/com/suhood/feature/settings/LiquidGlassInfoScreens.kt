package com.suhood.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.suhood.core.permissions.PermissionKind
import com.suhood.core.permissions.PermissionStatusManager
import com.suhood.feature.alarms.AlarmLockScreenHelper

// ── Liquid Glass tokens (lavender / deep purple, matching design refs) ─
private val Void = Color(0xFF0B0614)
private val Card = Color(0xFF161022)
private val CardElevated = Color(0xFF1C1528)
private val Border = Color(0x33B9A7FF)
private val Lavender = Color(0xFFB9A7FF)
private val LavenderBright = Color(0xFFD4C8FF)
private val TextPri = Color(0xFFF2EEFF)
private val TextSec = Color(0xFFB0A8C8)
private val TextDim = Color(0xFF7E7698)
private val OkBg = Color(0xFF1A3D2E)
private val OkFg = Color(0xFF7DDBA8)
private val OffBg = Color(0xFF2A2238)
private val IconTile = Color(0xFF221A30)

@Composable
private fun LgScaffold(
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF120A1E), Void, Color(0xFF0A0612))
                )
            )
    ) {
        // Soft ambient glow
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size(280.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0x22B9A7FF), Color.Transparent))
                )
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CardElevated)
                        .border(1.dp, Border, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPri,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    title,
                    color = TextPri,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                trailing?.invoke()
            }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun BrandHeader(
    subtitle: String,
    body: String? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Card)
            .border(1.dp, Border, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF3A2A5C), Color(0xFF1C1528)))
                )
                .border(1.dp, Border, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            // Simple mosque/dome mark via shield icon (no external asset required)
            Icon(Icons.Filled.Shield, null, tint = LavenderBright, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text("Suhood", color = TextPri, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Lavender, fontSize = 13.sp)
            if (body != null) {
                Spacer(Modifier.height(6.dp))
                Text(body, color = TextSec, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
private fun InfoCard(
    icon: ImageVector,
    title: String,
    body: String,
    trailingIcon: ImageVector? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Card)
            .border(1.dp, Border, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(IconTile),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = Lavender, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPri, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(body, color = TextSec, fontSize = 13.sp, lineHeight = 18.sp)
        }
        if (trailingIcon != null) {
            Spacer(Modifier.width(8.dp))
            Icon(trailingIcon, null, tint = Lavender.copy(alpha = 0.55f), modifier = Modifier.size(36.dp))
        }
    }
}

@Composable
private fun NumberedTermCard(num: Int, title: String, body: String, icon: ImageVector) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Card)
            .border(1.dp, Border, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(IconTile),
            contentAlignment = Alignment.Center
        ) {
            Text("$num", color = Lavender, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPri, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(body, color = TextSec, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Icon(icon, null, tint = Lavender.copy(alpha = 0.5f), modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun FooterBrand() {
    Column(
        Modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("—  Suhood  —", color = TextDim, fontSize = 12.sp)
        Text("Faith  ·  Focus  ·  Peace", color = TextDim, fontSize = 11.sp)
    }
}

// ── Public screens ───────────────────────────────────────────────────

@Composable
fun LiquidGlassAboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val version = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.1.0"
    }
    LgScaffold(title = "About Suhood", onBack = onBack, trailing = {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(CardElevated)
                .border(1.dp, Border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Info, null, tint = Lavender, modifier = Modifier.size(18.dp))
        }
    }) {
        BrandHeader("Live Focused. Live Better.", "Version $version")
        Spacer(Modifier.height(14.dp))
        InfoCard(
            Icons.Filled.TrackChanges,
            "Our Mission",
            "Help Muslims spend less time distracted and more time reconnecting with Allah through Salah, Quran, Dhikr, and calm focus."
        )
        Spacer(Modifier.height(12.dp))
        InfoCard(
            Icons.Filled.Check,
            "Why Suhood?",
            "Free. Non-commercial. No ads. No subscriptions. No account required. Built as a personal tool — not a product for sale."
        )
        Spacer(Modifier.height(12.dp))
        InfoCard(
            Icons.Filled.Book,
            "Core features",
            "Prayer times & reminders, Focus sessions with gentle app limits, Quran reading, beneficial audio, and alarms that respect your schedule."
        )
        Spacer(Modifier.height(12.dp))
        InfoCard(
            Icons.Filled.Favorite,
            "FeatherTech",
            "Suhood is developed by FeatherTech under Syed Furqan. Built with care for faith and focus."
        )
        FooterBrand()
    }
}

@Composable
fun LiquidGlassPrivacyScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    LgScaffold(title = "Privacy", onBack = onBack, trailing = {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(CardElevated)
                .border(1.dp, Border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Lock, null, tint = Lavender, modifier = Modifier.size(18.dp))
        }
    }) {
        BrandHeader(
            "Your Privacy, Our Priority",
            "We respect your privacy and are committed to keeping your data safe and secure."
        )
        Spacer(Modifier.height(14.dp))
        InfoCard(
            Icons.Filled.Lock,
            "What We Store",
            "Suhood stores preferences, alarms, bookmarks, and focus history only on this device. No account is required. No ads, analytics SDKs, or cloud sync are included.",
            Icons.Filled.Lock
        )
        Spacer(Modifier.height(12.dp))
        InfoCard(
            Icons.Filled.PhoneAndroid,
            "Your Data, Your Control",
            "Your data stays on your device. You are in full control and can clear app data anytime from Android settings.",
            Icons.Filled.PhoneAndroid
        )
        Spacer(Modifier.height(12.dp))
        InfoCard(
            Icons.Filled.CloudOff,
            "No Internet Required",
            "Suhood works offline. We do not collect any data from the internet, and we do not track your activity.",
            Icons.Filled.CloudOff
        )
        Spacer(Modifier.height(12.dp))
        InfoCard(
            Icons.Filled.Favorite,
            "Our Commitment",
            "Your trust matters to us. Suhood is designed to be a simple, private, and peaceful companion for your faith and focus.",
            Icons.Filled.Favorite
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Card)
                .border(1.dp, Border, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Info, null, tint = Lavender, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    "If you have any questions, feel free to contact us at:",
                    color = TextSec,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "support.suhood@gmail.com",
                    color = LavenderBright,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:support.suhood@gmail.com"))
                            )
                        }
                    }
                )
                Text(
                    "instagram.com/suhood.app",
                    color = LavenderBright,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://www.instagram.com/suhood.app")
                                )
                            )
                        }
                    }
                )
            }
        }
        FooterBrand()
    }
}

@Composable
fun LiquidGlassTermsScreen(onBack: () -> Unit) {
    // Exact legal wording preserved from TERMS_SETTINGS_TEXT
    val sections = listOf(
        Triple(1, "Acceptance", "By using Suhood you agree to these Terms. If you do not agree, do not use the app.") to Icons.Filled.Handshake,
        Triple(2, "Purpose", "Suhood is a personal Islamic lifestyle tool for Salah reminders, focus protection, Quran, and Dhikr. It is not a substitute for scholarly guidance or medical advice.") to Icons.Filled.TrackChanges,
        Triple(3, "Permissions", "Features such as Salah app blocking require Accessibility, Usage Access, Notifications, and optionally Display over other apps. You may revoke these at any time in system Settings. Blocking depends on Android and OEM limits.") to Icons.Filled.Security,
        Triple(4, "Privacy", "Profile answers, plans, and preferences are stored on your device. Suhood does not sell personal spiritual data. Network is used only for optional content when those features are used.") to Icons.Filled.PrivacyTip,
        Triple(5, "Accuracy of prayer times", "Prayer times are calculated or customized by you. Always verify with your local mosque when needed.") to Icons.Filled.Schedule,
        Triple(6, "Acceptable use", "Do not misuse Accessibility or other permissions to harm devices, other apps, or people.") to Icons.Filled.Gavel,
        Triple(7, "No warranty", "Suhood is provided as-is. We do not guarantee uninterrupted blocking, alarms, or notifications on every OEM.") to Icons.Filled.Shield,
        Triple(8, "Limitation of liability", "To the fullest extent permitted by law, Suhood and its developers are not liable for indirect damages arising from use of the app.") to Icons.Filled.Gavel,
        Triple(9, "Changes", "We may update these Terms. Continued use after updates means acceptance of the revised Terms.") to Icons.Filled.Refresh,
        Triple(10, "Contact", "Support: support.suhood@gmail.com\nInstagram: https://www.instagram.com/suhood.app") to Icons.Filled.Email
    )
    LgScaffold(title = "Terms & Conditions", onBack = onBack, trailing = {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(CardElevated)
                .border(1.dp, Border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Description, null, tint = Lavender, modifier = Modifier.size(18.dp))
        }
    }) {
        BrandHeader("Live Focused. Live Better.")
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(IconTile)
                .border(1.dp, Border, RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text("Last updated: October 2026", color = TextSec, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "By using Suhood you agree to these Terms. If you do not agree, do not use the app.",
            color = TextSec,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(14.dp))
        sections.forEach { (triple, icon) ->
            val (num, title, body) = triple
            NumberedTermCard(num, title, body, icon)
            Spacer(Modifier.height(10.dp))
        }
        FooterBrand()
    }
}

@Composable
fun LiquidGlassPermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var snap by remember { mutableStateOf(PermissionStatusManager.snapshot(context)) }
    var alarmCap by remember { mutableStateOf(AlarmLockScreenHelper.snapshot(context)) }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                snap = PermissionStatusManager.snapshot(context)
                alarmCap = AlarmLockScreenHelper.snapshot(context)
                runCatching {
                    com.suhood.core.permissions.PermissionReminderScheduler.reschedule(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LgScaffold(title = "Permissions", onBack = onBack, trailing = {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(CardElevated)
                .border(1.dp, Border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Lock, null, tint = Lavender, modifier = Modifier.size(18.dp))
        }
    }) {
        BrandHeader(
            "Privacy. Control. Peace.",
            "Suhood only asks for access when a feature needs it. You can change these anytime in system settings."
        )
        Spacer(Modifier.height(14.dp))

        // Focus blocking status
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Card)
                .border(1.dp, Border, RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Shield, null, tint = Lavender, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "Focus blocking status",
                    color = TextPri,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                val active = snap.blockingCapability.isReliableBlocking
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) OkBg else OffBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (active) "Active" else "Inactive",
                        color = if (active) OkFg else TextDim,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(snap.blockingCapability.statusMessage, color = TextSec, fontSize = 13.sp, lineHeight = 18.sp)
        }

        Spacer(Modifier.height(12.dp))

        // Lock-screen alarms summary
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Card)
                .border(1.dp, Border, RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Alarm, null, tint = Lavender, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "Lock-screen alarms",
                    color = TextPri,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(alarmCap.statusMessage, color = TextSec, fontSize = 13.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(8.dp))
            listOf(
                "Notifications" to alarmCap.notificationsGranted,
                "Exact alarms" to alarmCap.exactAlarmGranted,
                "Full-screen intent" to alarmCap.fullScreenIntentGranted
            ).forEach { (label, ok) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (ok) "✓" else "○", color = if (ok) OkFg else TextDim, fontSize = 13.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(label, color = if (ok) OkFg else TextDim, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            OemActionRow("Battery optimization", Icons.Filled.BatteryChargingFull) {
                AlarmLockScreenHelper.openBatteryOptimizationSettings(context)
            }
            Spacer(Modifier.height(8.dp))
            OemActionRow("Background autostart (OEM)", Icons.Filled.Apps) {
                AlarmLockScreenHelper.openOemAutostartSettings(context)
            }
            Spacer(Modifier.height(8.dp))
            OemActionRow("Show on Lock screen (OEM)", Icons.Filled.Lock) {
                AlarmLockScreenHelper.openOemLockScreenShowSettings(context)
            }
            if (alarmCap.isXiaomiFamily) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Xiaomi / MIUI: enable Background autostart, set Show on Lock screen to Always allow, and allow Alarms & reminders for Suhood.",
                    color = TextDim,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Individual permission rows from PermissionStatusManager
        snap.items
            .filter {
                it.applicability != com.suhood.core.permissions.PermissionApplicability.NOT_APPLICABLE
            }
            .forEach { item ->
                val enabled = item.granted
                val statusLabel = if (enabled) "Enabled" else "Off"
                val icon = when (item.kind) {
                    PermissionKind.NOTIFICATIONS -> Icons.Filled.Notifications
                    PermissionKind.USAGE_ACCESS -> Icons.Filled.Apps
                    PermissionKind.ACCESSIBILITY -> Icons.Filled.Accessibility
                    PermissionKind.OVERLAY -> Icons.Filled.PhoneAndroid
                    PermissionKind.LOCATION -> Icons.Filled.LocationOn
                    PermissionKind.EXACT_ALARM -> Icons.Filled.Schedule
                    else -> Icons.Filled.Security
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Card)
                        .border(1.dp, Border, RoundedCornerShape(18.dp))
                        .clickable {
                            PermissionStatusManager.openSettingsFor(context, item.kind)
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(IconTile),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, tint = Lavender, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.title, color = TextPri, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(item.reason, color = TextDim, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (enabled) OkBg else OffBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            statusLabel,
                            color = if (enabled) OkFg else TextDim,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        null,
                        tint = TextDim,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Card)
                .border(1.dp, Border, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Info, null, tint = Lavender, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Your Privacy Matters", color = TextPri, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "These permissions help Suhood work better for you. No personal data is sold or shared.",
                    color = TextSec,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        FooterBrand()
    }
}

@Composable
private fun OemActionRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardElevated)
            .border(1.dp, Border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Lavender, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, color = TextPri, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextDim, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun LiquidGlassTipScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val upiId = "syedfurqan95@fam"
    val upiUri = "upi://pay?pa=$upiId&pn=Suhood%20Developer&cu=INR&tn=Tip%20for%20Suhood"
    val qrBitmap = remember {
        runCatching {
            val matrix = com.google.zxing.qrcode.QRCodeWriter().encode(
                upiUri,
                com.google.zxing.BarcodeFormat.QR_CODE,
                512,
                512,
                mapOf(com.google.zxing.EncodeHintType.MARGIN to 1)
            )
            val bmp = android.graphics.Bitmap.createBitmap(512, 512, android.graphics.Bitmap.Config.ARGB_8888)
            for (x in 0 until 512) for (y in 0 until 512) {
                bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
            bmp
        }.getOrNull()
    }

    LgScaffold(title = "Tip the developer", onBack = onBack, trailing = {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(CardElevated)
                .border(1.dp, Border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Favorite, null, tint = Lavender, modifier = Modifier.size(18.dp))
        }
    }) {
        Text(
            "Suhood is free and non-commercial.\nTipping is optional and never unlocks paid features.",
            color = TextSec,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Card)
                .border(1.dp, Border, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(IconTile),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Favorite, null, tint = Lavender, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("SYED FURQAN", color = TextPri, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("FeatherTech Founder", color = TextDim, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            if (qrBitmap != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "Payment QR for SYED FURQAN",
                        modifier = Modifier.size(220.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Lavender.copy(alpha = 0.25f))
                    .border(1.dp, Border, RoundedCornerShape(24.dp))
                    .clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(upiUri)))
                        }
                    }
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Open payment app", color = TextPri, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextPri, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        InfoCard(
            Icons.Filled.Info,
            "About Suhood",
            "Suhood helps Muslims reduce distractions and return to Salah, Quran, Dhikr, and calm focus.\n\nIt is a personal tool — not a product for sale:\n✓ Calculated prayer times and local reminders\n✓ Focus sessions that can gently interrupt apps\n✓ Quran reading and beneficial Islamic audio\n✓ Alarms that respect your schedule"
        )
        Spacer(Modifier.height(12.dp))
        // Purpose of Suhood section
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Card)
                .border(1.dp, Border, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(IconTile),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Shield, null, tint = LavenderBright, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Purpose of Suhood", color = TextPri, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("A peaceful life, closer to Allah", color = Lavender, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Suhood helps Muslims reduce distractions and return to Salah, Quran, Dhikr, and calm focus.",
                color = TextSec,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "It is a personal tool — not a product for sale:",
                color = TextPri,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            listOf(
                Icons.Filled.Schedule to "Calculated prayer times and local reminders on your device",
                Icons.Filled.Timer to "Focus sessions that can gently interrupt apps you choose to limit",
                Icons.Filled.Book to "Quran reading and beneficial Islamic audio",
                Icons.Filled.Alarm to "Alarms that respect your schedule"
            ).forEach { (ic, text) ->
                Row(
                    Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(ic, null, tint = Lavender, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(text, color = TextSec, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(IconTile)
                    .padding(12.dp)
            ) {
                Text(
                    "No ads. No subscriptions. No account.\nYour data stays on your phone.",
                    color = TextSec,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "If this project helps you, a tip via UPI is optional and gratitude. May Allah accept our efforts.",
                color = TextDim,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
            Spacer(Modifier.height(6.dp))
            Text("— Suhood developer", color = TextDim, fontSize = 12.sp)
        }
        FooterBrand()
    }
}
