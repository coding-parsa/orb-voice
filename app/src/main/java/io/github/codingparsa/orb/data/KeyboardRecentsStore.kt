package io.github.codingparsa.orb.data

import android.content.Context

/** Private on-device storage for recent emoji (disabled for password fields by the caller). */
class KeyboardRecentsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun recents(): List<String> {
        val raw = prefs.getString(KEY_RECENTS, null) ?: return emptyList()
        if (raw.isEmpty()) return emptyList()
        return raw.split(SEPARATOR).filter { it.isNotEmpty() }.distinct().take(MAX_RECENTS)
    }

    fun saveRecents(recents: List<String>) {
        val clean = recents.filter { it.isNotEmpty() && !it.contains(SEPARATOR) }.distinct().take(MAX_RECENTS)
        prefs.edit().putString(KEY_RECENTS, clean.joinToString(SEPARATOR)).apply()
    }

    /** Learned words for one keyboard dictionary, kept privately on this device. */
    fun userWords(dictId: String): List<String> {
        if (dictId.isBlank()) return emptyList()
        val raw = prefs.getString(KEY_USER_WORDS_PREFIX + dictId, null) ?: return emptyList()
        if (raw.isEmpty()) return emptyList()
        return raw.split(SEPARATOR).filter { it.isNotEmpty() }.distinct().takeLast(MAX_USER_WORDS)
    }

    fun addUserWord(dictId: String, word: String) {
        val clean = word.trim()
        if (dictId.isBlank() || clean.isEmpty() || clean.contains(SEPARATOR)) return
        val current = userWords(dictId).toMutableList()
        if (clean in current) return
        current.add(clean)
        val next = current.takeLast(MAX_USER_WORDS)
        prefs.edit().putString(KEY_USER_WORDS_PREFIX + dictId, next.joinToString(SEPARATOR)).apply()
    }

    private companion object {
        const val KEY_USER_WORDS_PREFIX = "user_words_"
        const val MAX_USER_WORDS = 200
        const val PREFS_NAME = "orb_keyboard"
        const val KEY_RECENTS = "recent_emoji"
        const val SEPARATOR = "\u001F"
        const val MAX_RECENTS = 30
    }
}
