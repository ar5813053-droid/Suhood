package com.suhood

import com.suhood.feature.alarms.AlarmChallengeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmChallengeLogicTest {

    @Test
    fun tapTarget_presetsAndLegacyTiers() {
        assertEquals(5, AlarmChallengeLogic.resolveTapTarget(5))
        assertEquals(10, AlarmChallengeLogic.resolveTapTarget(10))
        assertEquals(30, AlarmChallengeLogic.resolveTapTarget(30))
        assertEquals(5, AlarmChallengeLogic.resolveTapTarget(1))
        assertEquals(10, AlarmChallengeLogic.resolveTapTarget(2))
        assertEquals(15, AlarmChallengeLogic.resolveTapTarget(3))
        assertEquals(20, AlarmChallengeLogic.resolveTapTarget(4))
        assertEquals(30, AlarmChallengeLogic.resolveTapTarget(5))
        assertEquals(5, AlarmChallengeLogic.resolveTapTarget(0))
        assertEquals(12, AlarmChallengeLogic.resolveTapTarget(12))
    }

    @Test
    fun speech_matchesAwakePhrase() {
        assertTrue(AlarmChallengeLogic.matchesAwakePhrase("I am awake"))
        assertTrue(AlarmChallengeLogic.matchesAwakePhrase("i am awake"))
        assertTrue(AlarmChallengeLogic.matchesAwakePhrase("I'm awake"))
        assertTrue(AlarmChallengeLogic.matchesAwakePhrase("im awake"))
        assertTrue(AlarmChallengeLogic.matchesAwakePhrase("Yes I am awake now"))
        assertFalse(AlarmChallengeLogic.matchesAwakePhrase("hello"))
        assertFalse(AlarmChallengeLogic.matchesAwakePhrase("awake"))
        assertFalse(AlarmChallengeLogic.matchesAwakePhrase(""))
        assertFalse(AlarmChallengeLogic.matchesAwakePhrase("I am tired"))
    }

    @Test
    fun normalizeSpeech_stripsPunctuation() {
        assertEquals("i am awake", AlarmChallengeLogic.normalizeSpeech("I am awake!"))
        assertEquals("i am awake", AlarmChallengeLogic.normalizeSpeech("  I   am  awake  "))
    }
}
