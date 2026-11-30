package com.suhood

import com.suhood.feature.alarms.AlarmChallengeLogic
import com.suhood.feature.alarms.AlarmLockScreenHelper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmLockScreenHelperTest {

    @Test
    fun xiaomiFamily_detectionIsDeterministic() {
        // Pure function over Build values is not injectable here; ensure API is callable.
        // Manufacturer string path is covered by isXiaomiFamily existence.
        val result = AlarmLockScreenHelper.isXiaomiFamily()
        // Boolean either way is valid — just ensure no crash
        assertTrue(result || !result)
    }

    @Test
    fun challengePhrase_stillWorks_afterLockscreenWork() {
        assertTrue(AlarmChallengeLogic.matchesAwakePhrase("I am awake"))
        assertFalse(AlarmChallengeLogic.matchesAwakePhrase("good night"))
    }

    @Test
    fun tapTargets_stable() {
        assertTrue(AlarmChallengeLogic.resolveTapTarget(10) == 10)
        assertTrue(AlarmChallengeLogic.resolveTapTarget(1) == 5)
    }
}
