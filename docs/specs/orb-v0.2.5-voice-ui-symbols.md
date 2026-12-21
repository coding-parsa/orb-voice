# Orb v0.2.5 — Voice-bar UI, Transient Tips, Enter & Two-page Symbols

## Summary
Refine the keyboard chrome around the voice bubble, stop showing static helper
copy permanently, move cursor/clipboard tools out of the suggestion strip, fix
Enter inserting a newline in multiline apps (Telegram), and complete the symbol
keyboard with a second page.

## Goal
- Language chip is a mic-sized circle beside the voice bubble (left of mic by
  default, mirrored when Voice bubble side = Left), tapping it opens a
  side-anchored language/settings fan with no dim scrim; satellites follow the
  mic side (right for right thumb, left for left-handed mode).
- Idle helper text (`Hold to speak … / Tap for hands-free …`) appears briefly
  (~3.2 s) on first appearance/language change and fades out; status, live
  transcript, errors and no-model instructions stay visible.
- Cursor left/right and clipboard buttons live in the voice bar on the side
  opposite the mic (mirrored for left-handed mode); the suggestion strip gets
  full width and still hosts the Copy/Cut/Paste/Select-all menu when toggled.
- Multiline editors always get a newline from Enter (even if they report
  SEND/DONE/unspecified); single-line fields keep explicit actions
  Search/Go/Send/Next/Done.
- Symbols panel has two pages with a `#+=` / `123` toggle covering all standard
  ASCII punctuation/digits plus common math/currency/copyright and Persian
  punctuation (`, ، ؛ ؟ ٪`).

## Acceptance checks
- [x] Side-fan layout unit-tested (mirror, no overlap 1-6 items, 320 dp bounds).
- [x] Two-page symbols coverage unit-tested; toggle state unit-tested.
- [x] EnterKeyPolicy unit-tested for all IME actions + multiline.
- [x] JVM + host-engine tests + lint + APK verification pass (212 tests).
- [x] Physical: language chip/fan right & left-handed, transient tip fade,
      clipboard tool row, Enter newline in practice field, both symbols pages;
      Telegram EditorInfo inspected (`0x24001` multiline + `DONE`) handled as newline.
