# Orb v0.3.1 — Whole-Bar Mic Surface, Localized Recording Status, Inline Author/BiDi, Backspace Boost Bar, Optional Autocorrect

## Summary
Remove the small circular mic bubble and turn the entire top voice/quote
section into one large microphone button (tap anywhere for hands-free, hold
anywhere for push-to-talk, release to stop) with centered text inside. Localize
recording/status copy to the keyboard language, show the quote author inline in
accent color, fix Persian punctuation/Latin-brand BiDi, visualize backspace
drag acceleration, and keep autocorrect as an optional default-off toggle.

## Whole voice bar as the mic
- Removed `VoiceBubble` and the inner 58 dp mic slot. The full-width/height
  voice bar is now a rounded button surface with the helper/support/quote text
  centered inside it; no separate mic or bubble on either side.
- Gesture semantics match the old bubble but anywhere on the bar:
  - short tap (Idle/Error) starts hands-free dictation;
  - press-and-hold starts recording and release (>=250 ms) stops;
  - tap/hold while recording stops; touch while loading/finishing is ignored;
  - tapping while the language fan is open collapses it;
  - tapping a clickable child (support slide, separate voice-language bubbles)
    keeps its own action because the bar gesture only claims unconsumed downs.
- Visual button state: subtle rounded surface; accent tint/border while
  pressed/recording/loading/finishing (recording tint follows mic level).
- "Fan side" setting (formerly “Voice bubble side”) now clearly positions the
  language fan/quick bubbles on right (default) or left.
- Quote text gets nearly the whole bar width, giving more space for large fonts.

## Localized recording/status copy (keyboard language)
- `voice_hints.txt` extended to 15 fields per language (20 languages):
  helper hold/tap, support text/CTA, plus
  `listening, speakNow, finishing, composing, loadingEngine, loadingModel,
  problem, retry, touchReady, addModel`.
- `VoiceHint`/`VoiceHintCatalog` parse the new fields and fall back to app UI
  strings for uncurated languages. The recording headline/transcript label,
  finishing, loading, error/retry, touch-ready and add-model prompts now use
  the active keyboard language (e.g. Persian `دارم گوش می‌دم…`,
  `حالا حرف بزن · برای پایان بزن یا رها کن`). Bubble wording updated to
  “Tap here to try again”.

## Inline author + BiDi fixes
- Quote author is appended inline after the quote with a non-breaking space and
  rendered in accent color (no dash, no separate author line). Font size
  auto-fits with `TextMeasurer` (max 4 lines expanded / 3 compact, height
  bounded) so quote+author stay inside the slide without tiny unreadable text.
- `TextStyle(textDirection = Rtl)` is passed for RTL quote languages, fixing
  Persian trailing periods appearing on the wrong side while centered.
- `BidiText.isolateLatinRuns` wraps Latin/digit phrases (including spaces
  between Latin words) in LRI…PDI inside RTL paragraphs, fixing “Orb” jumping in
  Persian support/helper copy and keeping mixed Latin names intact; applied to
  quotes, authors, helper/status/support and transcript direction detection.
- Cleaned 3 corrupt Persian deck rows (hybrid Latin fragments / literal
  `\r\n`) and added a test blocking Latin fragments in the Persian deck.

## Backspace boost bar
- While holding Backspace, a thin bar appears at the bottom of the Backspace
  key; dragging left fills it from 0% to 100% over 4 steps
  (`BackspaceRepeat.boostProgress`) in sync with the existing deletion
  acceleration. Unit-tested boundaries plus physical screenshot check.

## Optional autocorrect (default off)
- Autocorrect remains completely non-destructive: it never rewrites typed text.
- New Settings → Keyboard typing toggle **Autocorrect**, default **OFF**
  (persisted `keyboard_autocorrect_v2`). When enabled, a suspicious word after
  space shows a tappable `Maybe: …` chip; tapping replaces it, ignoring twice
  learns the typed word. With the default off, no hint/chip appears and words
  are learned normally. Translated in all 7 app locales.
- Existing suggestions, swipe and personal language model are unchanged.

## Acceptance checks
- [x] Whole bar acts as mic (tap hands-free / hold push-to-talk / release stop);
      no bubble remains; more horizontal/vertical space for quotes.
- [x] Recording/status texts localized for all 20 keyboard languages + fallback.
- [x] Author inline in accent color, no dash; long quotes auto-fit; Persian
      punctuation renders at the left end; Latin brand phrase isolated in RTL.
- [x] Backspace hold shows filling boost bar.
- [x] Autocorrect toggle default OFF; unit tests cover off (no hint) and on
      (non-destructive hint).
- [x] JVM + host tests, lint, script tests, APK verification, physical test.
