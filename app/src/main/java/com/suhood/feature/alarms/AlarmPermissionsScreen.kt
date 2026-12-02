package com.suhood.feature.alarms

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay

// ── Liquid Glass tokens ──────────────────────────────────────────────
private val Void = Color(0xFF050505)
private val CardBg = Color(0xFF141416)
private val CardBgElevated = Color(0xFF1A1A1C)
private val CardBorder = Color(0x28FFFFFF)
private val Silver = Color(0xFFE8E8EC)
private val SilverMuted = Color(0xFF9A9AA0)
private val SilverDim = Color(0xFF6B6B70)
private val BadgeOkBg = Color(0xFF1B3D2F)
private val BadgeOkFg = Color(0xFF7DDBA8)
private val BadgeWarnBg = Color(0xFF2A2A2E)
private val BadgeWarnFg = Color(0xFFC8C8D0)
private val IconTile = Color(0xFF1C1C1E)
private val AccentSoft = Color(0xFF5B6CFF)
private val ProgressTrack = Color(0xFF2A2A2E)
private val ProgressFill = Color(0xFF7DDBA8)

/**
 * Premium Liquid Glass Alarm Permissions center.
 * Reuses [AlarmLockScreenHelper] for honest status + settings deep-links.
 * OEM items stay NEEDS_MANUAL_CHECK and are never claimed granted.
 */
@Composable
fun AlarmPermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cap by remember { mutableStateOf(AlarmLockScreenHelper.snapshot(context)) }
    var visible by remember { mutableStateOf(false) }
    var xiaomiExpanded by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                cap = AlarmLockScreenHelper.snapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(Unit) {
        delay(40)
        visible = true
    }

    // Count only verifiable required rows (not NEEDS_MANUAL_CHECK / NOT_APPLICABLE)
    val verifiable = cap.rows.filter {
        it.status != AlarmLockScreenHelper.GrantStatus.NOT_APPLICABLE &&
            it.status != AlarmLockScreenHelper.GrantStatus.NEEDS_MANUAL_CHECK
    }
    val grantedCount = verifiable.count { it.status == AlarmLockScreenHelper.GrantStatus.ALLOWED }
    val totalVerifiable = verifiable.size.coerceAtLeast(1)
    val progress = (grantedCount.toFloat() / totalVerifiable).coerceIn(0f, 1f)
    val coreOk = cap.notificationsGranted && cap.exactAlarmGranted && cap.fullScreenIntentGranted
    val statusTitle = when {
        coreOk && !cap.isXiaomiFamily -> "All Set"
        coreOk && cap.isXiaomiFamily -> "Core Ready"
        grantedCount == 0 -> "Setup Incomplete"
        else -> "Action Required"
    }
    val statusDesc = when {
        coreOk && cap.isXiaomiFamily ->
            "Core permissions are good. Complete Xiaomi lock-screen and Autostart below."
        coreOk ->
            "Core alarm permissions look good."
        else -> cap.statusMessage
    }

    val iconFor = mapOf(
        "notifications" to Icons.Filled.Notifications,
        "exact_alarm" to Icons.Filled.Schedule,
        "full_screen_intent" to Icons.Filled.Alarm,
        "show_on_lock_screen" to Icons.Filled.Lock,
        "autostart" to Icons.Filled.PhoneAndroid,
        "battery" to Icons.Filled.BatteryChargingFull
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(Void)
    ) {
        // Soft ambient highlights
        // Ambient highlights use offset (negative padding throws IllegalArgumentException)
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 20.dp, y = 40.dp)
                .size(180.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x18FFFFFF), Color.Transparent)
                    )
                )
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-40).dp, y = (-80).dp)
                .size(160.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x10FFFFFF), Color.Transparent)
                    )
                )
        )

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Back
            Spacer(Modifier.height(8.dp))
            AnimatedVisibility(visible = visible, enter = fadeIn(tween(300))) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CardBgElevated)
                        .border(1.dp, CardBorder, CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onBack
                        ),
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

            Spacer(Modifier.height(20.dp))

            // Hero
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(400)) + slideInVertically(
                    tween(400, easing = FastOutSlowInEasing)
                ) { it / 8 }
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            "Alarm\nPermissions",
                            color = Silver,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 40.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Allow Suhood to wake you up on time,\neven when your phone is locked.",
                            color = SilverMuted,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }
                    HeroBell()
                }
            }

            Spacer(Modifier.height(28.dp))

            // Overall status
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(450, delayMillis = 60)) + slideInVertically(
                    tween(450, delayMillis = 60)
                ) { it / 10 }
            ) {
                GlassStatusCard(
                    title = statusTitle,
                    description = statusDesc,
                    progress = progress,
                    granted = grantedCount,
                    total = totalVerifiable,
                    allGood = coreOk
                )
            }

            Spacer(Modifier.height(16.dp))

            // Individual rows
            val preferred = listOf(
                "notifications", "exact_alarm", "full_screen_intent",
                "show_on_lock_screen", "autostart", "battery"
            )
            val ordered = preferred.mapNotNull { id -> cap.rows.find { it.id == id } } +
                cap.rows.filter { it.id !in preferred }

            ordered.forEachIndexed { index, row ->
                if (row.status == AlarmLockScreenHelper.GrantStatus.NOT_APPLICABLE) return@forEachIndexed
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(400, delayMillis = 80 + index * 40)) +
                        slideInVertically(tween(400, delayMillis = 80 + index * 40)) { it / 12 }
                ) {
                    Column {
                        GlassPermissionCard(
                            icon = iconFor[row.id] ?: Icons.Filled.Alarm,
                            title = row.title,
                            subtitle = row.reason.lineSequence().firstOrNull()?.take(72)
                                ?: row.reason.take(72),
                            status = row.status,
                            statusLabel = when (row.status) {
                                AlarmLockScreenHelper.GrantStatus.ALLOWED -> "Allowed"
                                AlarmLockScreenHelper.GrantStatus.NOT_ALLOWED -> "Not allowed"
                                AlarmLockScreenHelper.GrantStatus.NEEDS_MANUAL_CHECK -> "Open Settings"
                                else -> row.statusLabel
                            },
                            onClick = { row.open(context) }
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }

            // Xiaomi checklist
            if (cap.isXiaomiFamily) {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(400, delayMillis = 280))
                ) {
                    XiaomiChecklistCard(
                        expanded = xiaomiExpanded,
                        onToggle = { xiaomiExpanded = !xiaomiExpanded },
                        onOpenLock = { AlarmLockScreenHelper.openOemLockScreenShowSettings(context) },
                        onOpenAutostart = { AlarmLockScreenHelper.openOemAutostartSettings(context) },
                        onOpenBattery = { AlarmLockScreenHelper.openBatteryOptimizationSettings(context) }
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            // Need help
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(400, delayMillis = 320))
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(CardBg)
                        .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                        .clickable { AlarmLockScreenHelper.openAppDetails(context) }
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
                        Text(
                            "Need Help?",
                            color = Silver,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Make sure all permissions are enabled\nfor a smooth alarm experience.",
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
    }
}

@Composable
private fun HeroBell() {
    val scale = remember { Animatable(0.92f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
    }
    Box(
        Modifier
            .size(72.dp)
            .scale(scale.value)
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

@Composable
private fun GlassStatusCard(
    title: String,
    description: String,
    progress: Float,
    granted: Int,
    total: Int,
    allGood: Boolean
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardBg)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (allGood) BadgeOkBg else IconTile),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (allGood) Icons.Filled.Check else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = if (allGood) BadgeOkFg else SilverMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Permission Status",
                    color = SilverDim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    title,
                    color = Silver,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (allGood) BadgeOkBg else BadgeWarnBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    if (allGood) "Granted" else "Review",
                    color = if (allGood) BadgeOkFg else BadgeWarnFg,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            description,
            color = SilverMuted,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$granted of $total verified",
                color = SilverDim,
                fontSize = 12.sp
            )
            Text(
                "${(progress * 100).toInt()}%",
                color = if (allGood) BadgeOkFg else SilverMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (allGood) ProgressFill else AccentSoft,
            trackColor = ProgressTrack,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun GlassPermissionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    status: AlarmLockScreenHelper.GrantStatus,
    statusLabel: String,
    onClick: () -> Unit
) {
    val ok = status == AlarmLockScreenHelper.GrantStatus.ALLOWED
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardBg)
            .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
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
                .background(if (ok) BadgeOkBg else BadgeWarnBg)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            if (ok) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(BadgeOkFg)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                statusLabel,
                color = if (ok) BadgeOkFg else BadgeWarnFg,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            if (!ok) {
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

@Composable
private fun XiaomiChecklistCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenLock: () -> Unit,
    onOpenAutostart: () -> Unit,
    onOpenBattery: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardBg)
            .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.PhoneAndroid,
                contentDescription = null,
                tint = SilverMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Xiaomi checklist",
                    color = Silver,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "MIUI / HyperOS — complete these steps",
                    color = SilverDim,
                    fontSize = 12.sp
                )
            }
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = SilverDim
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column {
                Spacer(Modifier.height(12.dp))
                ChecklistStep("1", "Show on Lock Screen → Always allow", onOpenLock)
                ChecklistStep("2", "Background Autostart → Enable Suhood", onOpenAutostart)
                ChecklistStep("3", "Alarms & Reminders → Allow (if shown)", onOpenLock)
                ChecklistStep("4", "Battery → Unrestricted", onOpenBattery)
            }
        }
    }
}

@Composable
private fun ChecklistStep(num: String, text: String, onOpen: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(IconTile),
            contentAlignment = Alignment.Center
        ) {
            Text(num, color = SilverMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Text(text, color = SilverMuted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = SilverDim,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Compact entry for the main Alarm page — minimal vertical space.
 * Status reflects verifiable core permissions only.
 */
@Composable
fun CompactAlarmPermissionEntry(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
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

    val ready = cap.notificationsGranted && cap.exactAlarmGranted && cap.fullScreenIntentGranted
    val statusText = when {
        ready && cap.isXiaomiFamily -> "Core ready · check Xiaomi"
        ready -> "Ready"
        else -> "Action required"
    }

    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(IconTile),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Notifications,
                contentDescription = null,
                tint = Silver,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Alarm Permissions",
                color = Silver,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                statusText,
                color = if (ready) BadgeOkFg else SilverDim,
                fontSize = 12.sp
            )
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (ready) BadgeOkBg else Color(0xFF2A2A30))
                .border(1.dp, if (ready) Color(0x00000000) else CardBorder, RoundedCornerShape(14.dp))
                .clickable(onClick = onOpen)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(
                if (ready) "Review" else "Allow",
                color = if (ready) BadgeOkFg else Silver,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
