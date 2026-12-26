package com.vknxworks.recorderctrl

import java.io.IOException
import android.content.Context
import com.vknxworks.recorderctrl.data.Recordings
import com.vknxworks.recorderctrl.data.Transcripts
import com.vknxworks.recorderctrl.data.forgetSealed
import com.vknxworks.recorderctrl.data.crypto.DataKeyStore
import com.vknxworks.recorderctrl.data.crypto.KeystoreWrapper
import com.vknxworks.recorderctrl.data.lock.LockVault
import com.vknxworks.recorderctrl.data.settings.SettingsRepository
import com.vknxworks.recorderctrl.record.Player
import com.vknxworks.recorderctrl.record.RecorderService
import com.vknxworks.recorderctrl.transcribe.ModelStore
import com.vknxworks.recorderctrl.transcribe.TranscribeService
import com.vknxworks.recorderctrl.ui.lock.AppLock
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Manual dependency container; one per process. */
class AppContainer(val context: Context) {
    /** Background work that outlives a screen. A failure there must never close the app. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main + CoroutineExceptionHandler { _, _ -> })

    val settings = SettingsRepository(context, appScope)

    /**
     * The key the transcripts and the recordings index are encrypted with at rest. Nothing is asked of the phone's
     * secure hardware here: that happens on a background thread, when the recordings are first read.
     */
    private val dataKeys = DataKeyStore(context.filesDir, KeystoreWrapper("recorderctrl_data_at_rest"))

    val recordings = Recordings(context, dataKeys)
    private var retrying: Job? = null

    /** Transcripts, next to the recordings. */
    val transcripts = Transcripts(recordings, dataKeys)

    /** The speech-to-text model the user imported. */
    val models = ModelStore(context)

    /** Which tab to open (from the recording notification). */
    val openTab = MutableStateFlow<Int?>(null)

    /** The recording that was just saved, opened in the Recordings tab. */
    val justSaved = MutableStateFlow<Long?>(null)

    /** The app lock's PIN and fingerprint key (the shared Ctrl series lock). */
    val vault = LockVault(context, "recorderctrl")

    init {
        appScope.launch {
            recordings.load(RecorderService.state.value.part)
            transcripts.load()
        }
        // The phone's secure storage can be busy for a moment: asked again, further and further apart.
        recordings.onPending = {
            appScope.launch {
                if (retrying?.isActive == true) return@launch
                retrying = launch {
                    for (pause in listOf(1_000L, 4_000L, 15_000L, 60_000L, 300_000L)) {
                        delay(pause)
                        recordings.retry()
                        if (transcripts.unreadable.value.isNotEmpty()) transcripts.load()
                        if (!recordings.pending) break
                    }
                }
            }
        }
        appScope.launch { models.load() }
        // "Transcribe while charging": the job isn't kept over a restart, so it's set up again here.
        appScope.launch {
            settings.loaded.first { it }
            com.vknxworks.recorderctrl.transcribe.AutoTranscribe.schedule(context)
        }
        AppLock.onLocked = { onLocked() }
    }

    suspend fun enableLock(pin: String) {
        AppLock.markUnlocked()
        withContext(Dispatchers.Default) { vault.setUp(pin) }
    }

    /** After the PIN was confirmed. Nothing is sealed with the lock here. Throws, still on, when it can't or the app locked. */
    fun disableLock() = vault.turnOff()

    /**
     * The key behind the PIN can't be used any more and the fingerprint doesn't open the lock either. Unlike "Forgot
     * PIN?" everything stays: nothing is encrypted with that key. The old lock stays until [pin] is saved, so cut off
     * before that, this can be done again.
     */
    suspend fun replaceLostLock(pin: String): Unit = withContext(Dispatchers.Default) { vault.setUp(pin) }

    /**
     * "Forgot PIN?": the PIN can't be recovered, and skipping it would make the lock pointless, so every
     * recording and setting is deleted and the lock turned off.
     */
    suspend fun forgetEverything(): Boolean {
        // First: when this fails, nothing else has gone and the lock stays on.
        try {
            settings.safe.wipe()
        } catch (_: IOException) {
            return false
        }
        if (RecorderService.state.value.active) RecorderService.send(context, RecorderService.ACTION_DISCARD)
        Player.stop()
        TranscribeService.cancel(context)
        // Something stayed: the lock stays too.
        val deleted = forgetSealed(dataKeys, {
            if (!recordings.deleteAll()) throw IOException("a file stayed")
            transcripts.clear()
        })
        if (!deleted) return false
        // The lock last; when that can't be saved it stays on.
        try {
            vault.disable()
        } catch (_: java.io.IOException) {
            return false
        }
        AppLock.markUnlocked()
        return true
    }

    fun onLocked() {
        Player.pause()
        vault.close()
    }

    fun onUnlocked() {
        AppLock.markUnlocked()
    }
}

val Context.container: AppContainer
    get() = (applicationContext as RecorderCtrlApp).container
