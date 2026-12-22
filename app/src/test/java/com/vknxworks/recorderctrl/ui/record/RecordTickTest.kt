package com.vknxworks.recorderctrl.ui.record

import com.vknxworks.recorderctrl.record.PlaybackControls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordTickTest {
    @Test
    fun ringGoesRoundOnceAMinute() {
        assertEquals(0f, RecordTick.fraction(0), 0f)
        assertEquals(0.5f, RecordTick.fraction(30_000), 1e-6f)
        assertEquals(0.25f, RecordTick.fraction(75_000), 1e-6f)
        assertEquals(0f, RecordTick.fraction(-5), 0f)
    }

    @Test
    fun glowMovesInThreeDegreeSteps() {
        // 120 steps a turn: the same step for half a second, so the blur is drawn twice a second, not ten times.
        assertEquals(RecordTick.glowStep(RecordTick.fraction(1_000)), RecordTick.glowStep(RecordTick.fraction(1_400)), 0f)
        assertTrue(RecordTick.glowStep(RecordTick.fraction(1_500)) > RecordTick.glowStep(RecordTick.fraction(1_400)))
        assertEquals(1f, RecordTick.glowStep(1.5f), 0f)
        // Never ahead of the ring.
        for (ms in 0L..60_000L step 137) assertTrue(RecordTick.glowStep(RecordTick.fraction(ms)) <= RecordTick.fraction(ms))
    }

    @Test
    fun slowerUnderTheTabBar() {
        assertEquals(100L, RecordTick.delayMs(false))
        assertTrue(RecordTick.delayMs(true) >= 250L)
    }

    @Test
    fun nameInTheMediaControlsOnlyWhenAskedAndUnlocked() {
        val generic = "Playing a recording"
        assertEquals(generic, PlaybackControls.controlsTitle("Meeting", generic, nameInControls = false, lockEnabled = false))
        assertEquals("Meeting", PlaybackControls.controlsTitle("Meeting", generic, nameInControls = true, lockEnabled = false))
        assertEquals(generic, PlaybackControls.controlsTitle("Meeting", generic, nameInControls = true, lockEnabled = true))
        assertEquals(generic, PlaybackControls.controlsTitle(" ", generic, nameInControls = true, lockEnabled = false))
    }
}
