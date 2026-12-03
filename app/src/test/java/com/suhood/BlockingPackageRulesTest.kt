package com.suhood

import com.suhood.feature.focus.BlockingPackageRules
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockingPackageRulesTest {

    private val self = "com.suhood.app"

    @Test
    fun neverBlocksSuhoodOrLauncher() {
        assertTrue(BlockingPackageRules.isAllowlisted(self, self))
        assertTrue(BlockingPackageRules.isAllowlisted("com.miui.home", self))
        assertTrue(BlockingPackageRules.isAllowlisted("com.android.systemui", self))
        assertTrue(BlockingPackageRules.isAllowlisted("com.google.android.apps.nexuslauncher", self))
    }

    @Test
    fun chromeIsNotAllowlisted() {
        // Regression: blanket "com.android." used to exempt Chrome
        assertFalse(BlockingPackageRules.isAllowlisted("com.android.chrome", self))
        assertFalse(BlockingPackageRules.isAllowlisted("com.chrome.beta", self))
    }

    @Test
    fun chromeAndYoutubeMatchWhenSelected() {
        val blocked = setOf("com.android.chrome", "com.google.android.youtube", "com.instagram.android")
        assertTrue(
            BlockingPackageRules.matchesBlockedStrict("com.android.chrome", blocked, self, null)
        )
        assertTrue(
            BlockingPackageRules.matchesBlockedStrict("com.google.android.youtube", blocked, self, null)
        )
        assertTrue(
            BlockingPackageRules.matchesBlockedStrict("com.instagram.android", blocked, self, null)
        )
        // Family: selecting youtube blocks youtube music-style packages containing youtube
        assertTrue(
            BlockingPackageRules.matchesBlockedStrict(
                "com.google.android.apps.youtube.music", blocked, self, null
            )
        )
    }

    @Test
    fun unselectedAppsNotBlocked() {
        val blocked = setOf("com.instagram.android")
        assertFalse(
            BlockingPackageRules.matchesBlockedStrict("com.android.chrome", blocked, self, null)
        )
        assertFalse(
            BlockingPackageRules.matchesBlockedStrict("com.google.android.youtube", blocked, self, null)
        )
    }

    @Test
    fun blankAndEmptyNeverMatch() {
        assertFalse(
            BlockingPackageRules.matchesBlockedStrict("", setOf("com.foo"), self, null)
        )
        assertFalse(
            BlockingPackageRules.matchesBlockedStrict("com.foo", emptySet(), self, null)
        )
    }
}
