package com.vknxworks.recorderctrl.data

import com.vknxworks.recorderctrl.data.crypto.DataKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * "Forgot PIN?": deletes everything that is encrypted with the data key ([wipes], each of which throws when something
 * stays) and then the key itself. False when something is still there.
 *
 * Twice, because a change can still be on its way to the disk with the key of before while that key goes. A wipe waits for
 * it and takes it along; whatever is saved after that gets the new key.
 */
suspend fun forgetSealed(keys: DataKeyStore, vararg wipes: suspend () -> Unit): Boolean = try {
    wipes.forEach { it() }
    if (withContext(Dispatchers.IO) { keys.forget() }) {
        wipes.forEach { it() }
        true
    } else {
        false
    }
} catch (_: IOException) {
    false
}
