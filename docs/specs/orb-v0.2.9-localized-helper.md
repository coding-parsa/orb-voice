# Orb v0.2.9 — Localized Voice Helper, First 2 Days Only

## Summary
Show the idle `Hold to speak / Tap for hands-free` helper text in the active
dictation language (native script), and only during the first 2 days after
first use; after that the helper never appears and quotes (if enabled) start
immediately.

## Behavior
- `assets/keyboard/voice_hints.txt` contains 20 curated language entries
  (`lang<US>hold<US>tap`) with native-script strings: en, fa, ar, tr, es, fr, de,
  ru, it, pt, zh, ja, ko, hi, ur, he, nl, pl, uk, id (aliases ar-*/zh-*/ja-*
  resolve through the same canonical mapper as quote decks).
- `VoiceHintCatalog` loads hints lazily from the asset. Unknown languages fall
  back to the app UI localized strings.
- `KeyboardRecentsStore` stores `helper_first_seen_at` on first IME controller
  initialization. `HelperHintRules.isWithinFirstWindow` allows the helper only
  when `0 <= now - firstSeenAt <= 48h`.
- Voice bar shows the helper for 3.2 s on first show/language change only if
  within the 2-day window; otherwise it goes straight to the quote slideshow.
  Quotes themselves remain governed by the `Quotes & support` setting.

## Layout & timing polish (same release)
- Removed the empty 34 dp suggestion strip gap: total keyboard header height is
  fixed at 92 dp across keys/symbols — when suggestions/hints/composing are
  shown the strip takes 34 dp and the voice bar is 58 dp; otherwise the voice
  bar expands to 92 dp and touches the keys directly, giving quotes a taller
  (84 dp) readable block (4 lines, 12.5–14.5 sp) with no app resize jump.
- Quote dwell time raised from 8 s to **15–22 s** scaling with text length
  (`15000 + 40 ms/char`, capped at 22000); support slide stays 15 s.
- Persian helper copy humanized: `نگه دار تا حرف بزنی · %s` and
  `یه بار بزن شروع می‌شه، باز بزن تموم می‌شه` (no “دست‌آزاد”/“تپ کن”).

## Acceptance checks
- [x] Helper strings localized for all 20 curated languages; aliases tested.
- [x] First-window rule tested at 0, 24 h, 48 h, 48 h + 1 ms, and clock-back.
- [x] JVM + host tests, lint, script tests, APK verification.
- [x] Physical phone: English helper shows English copy; switching to Persian
      with English app UI shows Persian helper text (`نگه دار و حرف بزن · فارسی` /
      `تپ کن برای دست‌آزاد · برای توقف رها کن`).
- [ ] 48-hour expiry not physically waited (unit-tested).
- [x] Physical phone: no empty gap between voice/quote bar and keys; idle quotes 4 lines larger; typing shows suggestions strip with same total height; new Persian wording verified.
