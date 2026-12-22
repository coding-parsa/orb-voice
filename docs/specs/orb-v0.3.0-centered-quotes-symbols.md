# Orb v0.3.0 — Centered Keyboard-Language Copy, No Language Chip, Full-Bar Transitions, Language Symbols/Digits, Smart Typing Flow

## Summary
Polish the idle voice/quote area, remove the language chip, make quote
transitions span the whole voice bar behind the mic, localize symbol sets and
digits per keyboard language, and add common Gboard-style typing flow rules.

## Keyboard-language centered copy (helper, support, quotes)
- The first-use helper, the periodic support request and all quote slides use
  the **active keyboard language** (20 curated languages from
  `assets/keyboard/voice_hints.txt` + per-language quote decks).
- All three are **center-aligned** (not RTL-right / LTR-left): quote text,
  author line, helper two-line block and support text/CTA.
- Quote author is shown in the accent color only; the `—` prefix was removed.
- Support slide text/CTA now come from the keyboard-language hint entry with
  the app UI string as fallback for uncurated languages.

## Language chip removed
- The circular `EN`/`FA` shortcut beside the mic is removed completely.
- The language/Orb-settings fan remains reachable by **long-pressing the globe
  key** (short tap still cycles pinned languages). The keyboard layout itself
  already shows the typing language, and the mic dictation language follows it
  in the default Sync mode.

## Full-voice-bar quote transitions
- `QuoteOverlayState` is hoisted to `VoiceBar`; `QuoteBarEffectOverlay` draws
  the 24 procedural transition effects across the **entire voice-bar section**
  (full width and height) as the bottom layer of the bar.
- Text and language quick bubbles draw above the effect and the **mic bubble
  stays in front**, so lightning/particles/etc. pass behind it and cover the
  full section instead of only the text box. Bar clipping prevents bleed into
  the keys.

## Language-specific symbols and digits
- `KeyboardLayouts.symbolsRows(page, languageCode, localDigits)` and
  `symbolsBottomRow(page, languageCode)` now build language-aware layers:
  - Persian / Urdu / Arabic-script / Sorani: `؟`, `،`, `؛`, `٪`, `«»` on the
    symbol pages; comma key is `،` (long-press `,`). English/French/Spanish
    symbol pages no longer receive Persian punctuation.
  - Persian/Urdu digits `۱۲۳۴۵۶۷۸۹۰`; Arabic/Sorani `١٢٣٤٥٦٧٨٩٠`; digits keep
    their original 1–9–0 layout order and long-press offers the other digit
    script.
  - Spanish adds `¿¡` (long-press `?` / `!`); Russian/Ukrainian add `№`.
  - Non-RTL pages replace Arabic-only `٪`/`؛` with `‰`/`§`, and every ASCII
    punctuation symbol remains reachable for English.
- New Settings → Keyboard typing toggle **Persian digits** (default **ON**,
  persisted as `keyboard_persian_digits`, reset ON): switching it off shows
  English digits on Persian/Arabic/Urdu keyboards while keeping their local
  punctuation. UI strings added for all 7 app locales.

## Smart typing flow (Gboard-style)
Implemented/verified rules:
- **Symbols → Space returns to letters:** pressing space on the symbols panel
  inserts the space, returns to the letter layout, resets to symbol page 0,
  and keeps the pending auto-capitalization from the inserted punctuation.
- **Symbols → Enter returns to letters:** performs the editor action/newline
  and returns to letters on page 0.
- **Punctuation auto-capitalization:** `.` `!` `?` `؟` schedule Shift for the
  next sentence (from letter keys, symbol keys, or double-space period).
- **Double-space period auto-capitalizes:** two quick spaces insert `. ` and
  shift the next letter (case-bearing layouts).
- **Double-tap Shift locks Caps Lock; single Shift releases after one char.**
- **Existing retained behaviors:** hold-to-repeat Backspace with drag-left
  acceleration, long-press alternate-character/digit popups, emoji search and
  recents, swipe typing (optional, jitter-safe), suggestion strip with
  personal language model, non-destructive `Maybe:` spell hints, globe short-tap
  language cycle + long-press language fan, mixed voice + touch typing.

## Acceptance checks
- [x] Quotes/helper/support use keyboard language and centered alignment;
      author has no dash (color only).
- [x] Language chip absent; long-press globe opens fan (short tap cycles).
- [x] Transition overlay spans full voice bar and draws behind mic.
- [x] English symbols contain no `؟،؛٪«»`; Persian symbols use them and
      Persian digits by default; setting switches to English digits.
- [x] Space/Enter from symbols return to letters; double-space caps next letter.
- [x] JVM + host tests, lint, script tests, APK verification.
- [x] Physical Redmi Note 10 Pro: helper/quotes centered in FA/EN, no chip,
      long-press globe fan works, FA symbols show `؟ ، ؛` + Persian digits and
      space returns to letters, EN symbols have no Persian punctuation,
      Settings shows Persian digits toggle ON, recorded transition lightning
      spans full bar behind mic.
