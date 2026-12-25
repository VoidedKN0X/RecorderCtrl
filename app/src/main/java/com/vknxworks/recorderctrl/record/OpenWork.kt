package com.vknxworks.recorderctrl.record

/** What the recorder service still has to do. A recording can begin while the one before it is being saved. Main thread only. */
internal class OpenWork {
    private var saves = 0

    fun saveBegins() { saves++ }
    fun saveEnds() { saves-- }

    /** The service may end, and the page starts afresh. */
    fun none(recording: Boolean): Boolean = !recording && saves == 0
}
