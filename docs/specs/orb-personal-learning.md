# Orb Personal Learning (Phase 1)

## Summary
Replace the 200-word personal list with a bounded, private, on-device personal
language model: thousands of learned words with frequency/recency, personal word
bigrams for context-aware suggestions and spell-hint validation, and lightweight
feedback from accepted/ignored hints. No neural network or extra runtime yet;
Phase 2 can layer a tiny downloadable neural reranker on this data model.

## Goal
- Learn thousands of words per language from typed text and voice transcripts,
  not just 200, with tiny storage and negligible CPU/memory.
- Use the previous word (personal bigram context) to rank suggestions and to
  avoid flagging words/collocations the user actually writes.
- Stop repeating unwanted spell hints: ignoring the same hint twice teaches the
  keyboard that the typed word is intentional.
- Keep everything private/on-device, excluded from password fields, bounded and
  non-destructive (autocorrect stays off by default; hints never auto-apply).

## Non-goals
- No neural model inference/training or new dependency in this phase.
- No cloud sync, telemetry, or typing data leaving the device.
- No change to the bundled base dictionaries, swype decoding, or autocorrect
  default behavior.
- No new UI beyond existing suggestion strip / `Maybe:` hint semantics.

## Current behavior
- `KeyboardController` keeps one `LinkedHashSet<String>` per dictionary loaded
  through `KeyboardRecentsStore.userWords/addUserWord`, capped at 200 words.
- Learning skips bundled dictionary words and password fields; occurrences are
  not counted and there is no word context.
- Suggestions list personal prefix matches first, then base dictionary results.
- `computeSpellHint` shows `Maybe: ...` for any non-dictionary/non-personal word
  with an edit-distance candidate; ignoring a hint has no effect.

## Proposed behavior
### Data model (`PersonalLanguageModel`, `PersonalLanguageSnapshot`, codec)
- Per dictionary id, keep:
  - words: normalized key -> display text, count, lastUsed, max **10,000**;
  - bigrams: `(previous normalized, next normalized)` -> count, max **20,000**;
  - rejected hints: `(original normalized, suggestion normalized)` -> count, max **2,000**.
- Bounds are enforced by least-recently-used / lowest-frequency eviction; all
  collections are private to the app.
- Word text is restricted to word tokens (letters/marks, apostrophe, ZWNJ) and
  sanitized; malformed persisted records are ignored safely.
- Persistence is encoded by a pure `PersonalLanguageCodec` (versioned line
  format, `\u001F` field separators) into private SharedPreferences under
  `personal_model_v1_<dictId>`, debounced in `KeyboardRecentsStore` so typing
  never blocks on serialization/disk. Older `user_words_<dictId>` entries are
  migrated once on load.

### Learning
- Typed committed words (space, enter, suggestion tap, swipe, accepted spell
  fix, punctuation commit) increment the personal word count/recency when not
  already in the bundled dictionary, and always record the bigram from the
  previously committed word when available. Words of length >= 2 are learned;
  password fields never learn and suggestions-disabled skips typed learning.
- Voice transcripts record token unigrams (non-dictionary) and adjacent token
  bigrams in the transcript language; password fields remain excluded.
- Context resets on editor attach/detach, language switch, enter, sentence-end
  punctuation, paste/cut and backspacing past the current word.

### Suggestions and hints
- Suggestion candidates merge personal matches (personal words and personal
  bigram predictions starting with the typed prefix) with base dictionary
  suggestions, ranked by personal frequency + bigram context (stable base order
  when personal score is zero), deduplicated case-insensitively, max 3.
- Spell-hint suppression: a word already in the personal model or part of a
  personal bigram with the previous word is treated as known; if a hint is
  ignored twice for the same `(original, suggestion)` pair, that pair is
  suppressed and the original word is learned as intentional.
- Tapping `Maybe:` records an accepted correction, clears rejection history for
  that pair, and learns the corrected word. Non-destructive behavior and cursor
  safety stay unchanged.

### Limits
- Defaults: 10,000 words / 20,000 bigrams / 2,000 rejected hints per language;
  encoded storage target under ~2 MB per language; no per-keystroke disk writes.

## Edge cases
- Corrupt/legacy prefs, empty dict id, control characters in tokens, oversized
  snapshots, duplicate normalized words, case differences.
- Password fields: no learning, no suggestions, no hint feedback.
- Rapid typing: persistence debounced; model updates in memory only.
- Language switch during composing word: context cleared; no cross-language
  leakage.
- Deterministic unit tests for eviction, ranking, bigram learning, rejection
  suppression, snapshot/codec round-trip, migration and malformed input.

## Acceptance checks
- [x] `PersonalLanguageModelTest` covers word/bigram/rejection learning, bounds,
      context ranking, suppression threshold, persistence round-trip and bad data.
- [x] `KeyboardControllerTest` updates cover: >200 words learned; personal
      bigram context ranks suggestions; unknown word in personal bigram avoids
      hint; ignoring same hint twice suppresses it; accepted hint learns word;
      password/voice/editor-reset edge cases.
- [x] `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease ...` passes (204 JVM tests, 0 failures; lint 0 errors / 32 warnings).
- [x] `scripts/test-host-engine.sh` passes (204 tests, 0 failures, 0 skipped).
- [x] Release APK `verify-apk.sh` passes; version bumped to `0.2.3` / code 6.
- [x] Physical phone smoke: v0.2.3 release APK updated over v0.2.2 on Redmi Note 10 Pro; legacy `zxqv` suggestion migrated, `wrold` hint suppressed after two ignores and persisted across force-stop/relaunch, no visible input lag.

## Open questions
None blocking; Phase 2 neural pack remains future work after this phase is
verified on the phone.
