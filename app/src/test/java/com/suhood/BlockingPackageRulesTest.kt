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
    fun exactBlockedMatches() {
        val blocked = setOf("com.instagram.android")
        assertTrue(
            BlockingPackageRules.matchesBlockedStrict(
                "com.instagram.android", blocked, self, null
            )
        )
        assertFalse(
            BlockingPackageRules.matchesBlockedStrict(
                "com.android.chrome", blocked, self, null
            )
        )
        assertFalse(
            BlockingPackageRules.matchesBlockedStrict(
                "com.miui.home", blocked, self, null
            )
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
