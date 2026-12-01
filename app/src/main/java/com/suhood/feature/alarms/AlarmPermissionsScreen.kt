package com.suhood.feature.alarms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.suhood.core.designsystem.components.GlassButton
import com.suhood.core.designsystem.components.GlassCard
import com.suhood.core.designsystem.components.ScreenHeader
import com.suhood.core.designsystem.theme.SuhoodSpacing
import com.suhood.core.designsystem.theme.SuhoodTypography
import com.suhood.core.designsystem.theme.suhoodColors

/**
 * Dedicated Alarm Permissions center — notifications, exact alarm, FSI,
 * Xiaomi Show on Lock screen, Autostart, battery. Refreshes on ON_RESUME.
 */
@Composable
fun AlarmPermissionsScreen(onBack: () -> Unit) {
    val colors = suhoodColors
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

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SuhoodSpacing.screenHorizontal)
            .padding(bottom = 32.dp)
    ) {
        ScreenHeader(title = "Alarm permissions", onBack = onBack)
        Spacer(Modifier.height(8.dp))
        Text(
            "For alarms to open on the lock screen without unlocking, grant these where available. Xiaomi needs two extra manual steps.",
            style = SuhoodTypography.bodyMedium,
            color = colors.textSecondary
        )
        Spacer(Modifier.height(12.dp))

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Status", style = SuhoodTypography.titleSmall, color = colors.textPrimary)
            Text(cap.statusMessage, style = SuhoodTypography.bodySmall, color = colors.textMuted)
            if (cap.isXiaomiFamily) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Xiaomi / MIUI / HyperOS detected — complete Show on Lock screen and Autostart below.",
                    style = SuhoodTypography.labelSmall,
                    color = Color(0xFFE0C36A)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        cap.rows.forEach { row ->
            if (row.status == AlarmLockScreenHelper.GrantStatus.NOT_APPLICABLE) return@forEach
            GlassCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Text(row.title, style = SuhoodTypography.titleSmall, color = colors.textPrimary)
                Text(row.reason, style = SuhoodTypography.bodySmall, color = colors.textMuted)
                Spacer(Modifier.height(6.dp))
                Text(
                    row.statusLabel,
                    style = SuhoodTypography.labelMedium,
                    color = when (row.status) {
                        AlarmLockScreenHelper.GrantStatus.ALLOWED -> Color(0xFF6FCF97)
                        AlarmLockScreenHelper.GrantStatus.NOT_ALLOWED -> Color(0xFFE0C36A)
                        AlarmLockScreenHelper.GrantStatus.NEEDS_MANUAL_CHECK -> Color(0xFF7EB6FF)
                        else -> colors.textMuted
                    }
                )
                Spacer(Modifier.height(10.dp))
                GlassButton(
                    text = row.actionLabel,
                    onClick = { row.open(context) },
                    primary = row.status != AlarmLockScreenHelper.GrantStatus.ALLOWED,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (cap.isXiaomiFamily) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Xiaomi checklist", style = SuhoodTypography.titleSmall, color = colors.textPrimary)
                Text(
                    "1. Show on Lock screen → Always allow\n" +
                        "2. Background Autostart → Enable for Suhood\n" +
                        "3. Alarms & reminders → Allow (system page if shown)\n" +
                        "4. Return here — statuses refresh automatically",
                    style = SuhoodTypography.bodySmall,
                    color = colors.textMuted
                )
            }
        }
    }
}
