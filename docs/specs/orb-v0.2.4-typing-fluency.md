# Orb v0.2.4 — Typing Fluency, No Auto-Replace, Reliable Voice Insert

## Summary
Fix three owner-reported issues without adding new features: stop automatic
word replacement, make touch typing as reliable/fluid as mainstream keyboards,
and never fall back to clipboard when the active field is available for voice
dictation.

## Goal
- Never silently rewrite a typed word. Suggestions and `Maybe:` hints stay
  non-destructive and require an explicit tap.
- Catch every touch: no dead gaps between keys, no accidental swipe from finger
  jitter, immediate key feedback, and smooth suggestions/key grid during typing.
- Voice dictation inserts into the focused field whenever a live connection
  exists (including apps that only deliver the connection in
  `onStartInputView`); clipboard is only a last-resort loss fallback.

## Non-goals
- No new keyboard features or auto-complete modes.
- No changes to voice engine/models or personal-language data model.
- Swipe typing remains available only as an explicit opt-in (off by default),
  with stricter deliberate-gesture thresholds.

## Proposed behavior / implemented
1. **No autocorrect rewrite:** `KeyboardController.finishCurrentWord` always
   commits the typed word. The Settings toggle is removed; legacy preference is
   ignored. `Maybe:` hint is always available for suspicious unknown words.
2. **Swipe off by default & jitter-safe:** new `keyboard_swipe_v2` pref defaults
   false; `TouchGestureRules` requires >18 dp move to start and >=72 dp travel
   to decode; short movement falls back to the initially pressed key.
3. **Touch reliability/performance:**
   - `nearestHitBoxIndex` maps touches in key gaps/outer padding to the nearest
     key instead of dropping them.
   - Keys without alternate popups, plus Space/Enter/Shift/Backspace, fire on
     pointer down; Backspace deletes immediately then repeats with drag
     acceleration; popup keys still wait for up so long-press works.
   - Swipe letter centers are precomputed once per layout; keys/callbacks are
     stable Compose state so typing does not recompose the key grid.
   - `SuggestionEngine` uses a sorted prefix index (binary search) and
     allocation-free reusable DP rows for edit-distance scans; 1-2 character
     prefixes skip typo scans.
4. **Voice insertion fix:**
   - `ImeController` adopts a non-null connection in `onStartInputView`,
     `onWindowShown`, and capture start (`ensureCaptureEditor`), keeping wrapper
     identity stable so `capturedConnection === currentConnection` during a
     dictation.
   - `OrbEditor.finish` treats null cursor queries as unknown (still commits on
     a current connection) and tolerates case-only changes to the composing
     span; a visible moved/replaced span or stale connection still falls back
     to clipboard.

## Acceptance checks
- [x] Legacy `autocorrectEnabled=true` still never rewrites typed words; `Maybe:`
      hint remains tap-only.
- [x] Swipe defaults off; jitter thresholds/fallback unit-tested.
- [x] Gap/edge touch mapping and swipe rules unit-tested.
- [x] OrbEditor commits with null cursor queries and case-transformed composing;
      existing cursor-move safety tests still pass.
- [x] Full JVM tests + host-engine tests + lint + APK verification pass.
- [x] Physical phone: gap tap between q/w inserts a char, 40 rapid taps insert
      40 chars, backspace drag clears text, `teh ` stays unchanged with hint,
      voice dictation inserts in Google Messages without Copied.
