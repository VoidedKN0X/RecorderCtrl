package com.vknxworks.recorderctrl

import android.content.Intent
import android.os.Bundle

/**
 * Intents already taken, kept across process death. A task whose process Android ended in the background comes back
 * with the intent that reopened it (a notification, a shortcut, a link, a share) as its own, and that one must be
 * taken; one taken before the process ended (or before a rotation) must not be taken twice.
 */
class HandledIntents {
    private var keys: List<String> = emptyList()

    /** In onCreate: whether to take [intent] (a fresh start, or a recreated activity with an intent not taken yet). */
    fun shouldTake(savedInstanceState: Bundle?, intent: Intent?): Boolean {
        keys = savedInstanceState?.getStringArrayList(KEY).orEmpty()
        return intent != null && (savedInstanceState == null || key(intent) !in keys)
    }

    /** Remembers [intent] as taken. */
    fun taken(intent: Intent?) {
        if (intent != null) keys = remember(keys, key(intent))
    }

    fun save(outState: Bundle) = outState.putStringArrayList(KEY, ArrayList(keys))

    companion object {
        private const val KEY = "handled_intents"

        /** The newest ten, without repeats. */
        fun remember(keys: List<String>, key: String): List<String> = (keys - key + key).takeLast(10)

        /** A short fingerprint (no extras' contents end up in the saved state, which has a size limit). */
        @Suppress("DEPRECATION")
        fun key(i: Intent): String {
            val extras = runCatching { i.extras?.keySet()?.sorted()?.joinToString(",") { k -> "$k=${i.extras?.get(k)}" } }.getOrNull()
            return listOf(i.action, i.dataString, i.type, i.component?.className, extras).joinToString("|").hashCode().toString(16)
        }
    }
}
