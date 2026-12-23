package com.vknxworks.recorderctrl.ui.record

import com.vknxworks.recorderctrl.record.PlaybackControls
import org.junit.Assert.assertEquals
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
    fun placesOnlyChangeWithTheLengthOfTheTime() {
        assertEquals("0:00.0", RecordTick.template("0:47.3"))
        assertEquals(RecordTick.template("9:59.9"), RecordTick.template("1:23.4"))
        assertEquals("00:00.0", RecordTick.template("10:00.0"))
        assertEquals("0:00:00.0", RecordTick.template("1:02:03.4"))
    }

    @Test
    fun calmTenSecondsAfterTheLastTouch() {
        assertEquals(false, RecordTick.calm(now = 109_999, touched = 100_000))
        assertEquals(true, RecordTick.calm(now = 110_000, touched = 100_000))
        // A touch ends it at once, and the ten seconds start again.
        assertEquals(false, RecordTick.calm(now = 110_001, touched = 110_001))
        assertEquals(100L, RecordTick.wait(61_234, calm = false))
        assertEquals(266L, RecordTick.wait(61_234, calm = true))
        assertEquals(500L, RecordTick.wait(62_000, calm = true))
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
