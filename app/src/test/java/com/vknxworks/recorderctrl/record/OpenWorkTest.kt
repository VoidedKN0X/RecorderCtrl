package com.vknxworks.recorderctrl.record

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenWorkTest {
    @Test fun aRecordingThatBeganDuringASaveGoesOn() {
        val w = OpenWork()
        assertTrue(w.none(recording = false))
        w.saveBegins()
        assertFalse("still saving", w.none(recording = false))
        w.saveEnds()
        assertFalse("a new one runs", w.none(recording = true))
        // The new one ends while nothing else is being saved, and the other way round.
        w.saveBegins()
        w.saveBegins()
        w.saveEnds()
        assertFalse("the second save", w.none(recording = false))
        w.saveEnds()
        assertTrue(w.none(recording = false))
    }
}
