package com.vknxworks.recorderctrl

import org.junit.Assert.assertEquals
import org.junit.Test

/** Regression: intents were taken twice after a rotation, or not at all after Android ended the process. */
class HandledIntentsTest {
    @Test
    fun remembersTheNewestTenWithoutRepeats() {
        var keys = emptyList<String>()
        for (i in 1..12) keys = HandledIntents.remember(keys, "k$i")
        assertEquals((3..12).map { "k$it" }, keys)
        keys = HandledIntents.remember(keys, "k5")
        assertEquals("k5", keys.last())
        assertEquals(10, keys.size)
    }
}
