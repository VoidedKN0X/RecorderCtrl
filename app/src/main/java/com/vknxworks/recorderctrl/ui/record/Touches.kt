package com.vknxworks.recorderctrl.ui.record

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** When someone last touched the app or pressed a key. The Record page draws less often while nobody does. */
object Touches {
    private val _last = MutableStateFlow(0L)
    val last: StateFlow<Long> = _last

    /** From the activities' onUserInteraction. */
    fun note() { _last.value = SystemClock.elapsedRealtime() }
}
