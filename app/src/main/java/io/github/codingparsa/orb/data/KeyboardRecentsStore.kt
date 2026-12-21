package io.github.codingparsa.orb.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import io.github.codingparsa.orb.keyboard.PersonalLanguageCodec
import io.github.codingparsa.orb.keyboard.PersonalLanguageModel
import io.github.codingparsa.orb.keyboard.PersonalLanguageSnapshot
import io.github.codingparsa.orb.keyboard.PersonalWord

/**
 * Private on-device storage for recent emoji and per-language personal learning.
 * Personal updates are batched for a short interval so typing never blocks on serialization/disk.
 */
class KeyboardRecentsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())
    private val pendingModels = HashMap<String, PersonalLanguageModel>()
    private val flushRunnable = Runnable { flushPersonalLanguages() }

    fun recents(): List<String> {
        val raw = prefs.getString(KEY_RECENTS, null) ?: return emptyList()
        if (raw.isEmpty()) return emptyList()
        return raw.split(SEPARATOR).filter { it.isNotEmpty() }.distinct().take(MAX_RECENTS)
    }

    fun saveRecents(recents: List<String>) {
        val clean = recents.filter { it.isNotEmpty() && !it.contains(SEPARATOR) }.distinct().take(MAX_RECENTS)
        prefs.edit().putString(KEY_RECENTS, clean.joinToString(SEPARATOR)).apply()
    }

    /** Loads the private personal language model for one dictionary, migrating the old 200-word list. */
    fun personalLanguage(dictId: String): PersonalLanguageSnapshot {
        if (dictId.isBlank()) return PersonalLanguageSnapshot()
        val stored = prefs.getString(KEY_PERSONAL_PREFIX + dictId, null)
        if (stored != null) return PersonalLanguageCodec.decode(stored)
        val legacyRaw = prefs.getString(KEY_LEGACY_USER_WORDS_PREFIX + dictId, null)
        if (legacyRaw.isNullOrEmpty()) return PersonalLanguageSnapshot()
        val words = legacyRaw
            .split(SEPARATOR)
            .filter { it.isNotBlank() }
            .distinct()
            .takeLast(PersonalLanguageModel.MAX_WORDS)
            .map { PersonalWord(it.trim(), 1, 0L) }
        val snapshot = PersonalLanguageSnapshot(words = words)
        prefs.edit()
            .putString(KEY_PERSONAL_PREFIX + dictId, PersonalLanguageCodec.encode(snapshot))
            .remove(KEY_LEGACY_USER_WORDS_PREFIX + dictId)
            .apply()
        return snapshot
    }

    /** First-use timestamp for the temporary voice-bar helper hint (shown only first 2 days). */
    fun helperFirstSeenAt(): Long = prefs.getLong(KEY_HELPER_FIRST_SEEN, 0L)

    fun ensureHelperFirstSeenAt(now: Long): Long {
        val existing = helperFirstSeenAt()
        if (existing > 0L) return existing
        prefs.edit().putLong(KEY_HELPER_FIRST_SEEN, now).apply()
        return now
    }

    /** Total quote slides shown, used to surface the optional support message every 50 quotes. */
    fun quoteShownCount(): Int = prefs.getInt(KEY_QUOTE_COUNT, 0).coerceAtLeast(0)

    fun setQuoteShownCount(value: Int) {
        prefs.edit().putInt(KEY_QUOTE_COUNT, value.coerceAtLeast(0)).apply()
    }

    /** Schedules a debounced snapshot save; repeated typing updates reuse the same live model. */
    fun savePersonalLanguage(dictId: String, model: PersonalLanguageModel) {
        if (dictId.isBlank()) return
        if (pendingModels.isEmpty()) handler.postDelayed(flushRunnable, SAVE_BATCH_MS)
        pendingModels[dictId] = model
    }

    /** Flushes pending personal-model updates immediately (also used on shutdown/lifecycle hooks). */
    fun flushPersonalLanguages() {
        handler.removeCallbacks(flushRunnable)
        if (pendingModels.isEmpty()) return
        val batch = pendingModels.toMap()
        pendingModels.clear()
        val editor = prefs.edit()
        for ((dictId, model) in batch) {
            editor.putString(KEY_PERSONAL_PREFIX + dictId, PersonalLanguageCodec.encode(model.snapshot()))
        }
        editor.apply()
    }

    private companion object {
        const val KEY_LEGACY_USER_WORDS_PREFIX = "user_words_"
        const val KEY_PERSONAL_PREFIX = "personal_model_v1_"
        const val PREFS_NAME = "orb_keyboard"
        const val KEY_RECENTS = "recent_emoji"
        const val KEY_QUOTE_COUNT = "quote_shown_count"
        const val KEY_HELPER_FIRST_SEEN = "helper_first_seen_at"
        const val SEPARATOR = "\u001F"
        const val MAX_RECENTS = 30
        const val SAVE_BATCH_MS = 1000L
    }
}
