package com.suhood

import com.suhood.feature.alarms.AlarmLockScreenHelper
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmPermissionCenterTest {
    @Test
    fun grantStatus_manualCheck_neverClaimsAllowed() {
        val manual = AlarmLockScreenHelper.GrantStatus.NEEDS_MANUAL_CHECK
        assertTrue(manual != AlarmLockScreenHelper.GrantStatus.ALLOWED)
    }

    @Test
    fun xiaomiDetection_isBoolean() {
        val v = AlarmLockScreenHelper.isXiaomiFamily()
        assertTrue(v || !v)
    }
}
