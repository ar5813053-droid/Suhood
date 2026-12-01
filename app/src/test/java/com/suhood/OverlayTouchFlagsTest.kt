package com.suhood

import com.suhood.feature.focus.FocusChallengeOverlay
import com.suhood.feature.focus.SalahLockOverlay
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Overlay objects start unsuppressed. Suppress is set on user button taps
 * (instrumentation / device) — this guards the public API exists and defaults.
 */
class OverlayTouchFlagsTest {
    @Test
    fun salahOverlay_notSuppressedByDefault() {
        assertFalse(SalahLockOverlay.isSuppressed())
    }

    @Test
    fun focusOverlay_notSuppressedByDefault() {
        assertFalse(FocusChallengeOverlay.isSuppressed())
    }

    @Test
    fun isShowing_falseWhenNoWindowAttached() {
        assertFalse(SalahLockOverlay.isShowing())
        assertFalse(FocusChallengeOverlay.isShowing())
    }
}
