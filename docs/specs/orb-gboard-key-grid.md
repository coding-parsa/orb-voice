# Orb — Gboard-matched key grid and symbol pages

## Summary
Make Orb's touch-key grid (key positions, sizes, gaps, row centering, bottom row,
vertical rhythm) and `?123` symbol pages match Gboard as closely as possible so
users can type with familiar muscle memory, while keeping Orb's voice/quote bar,
themes, glass styling, fonts and icons.

Owner decisions (2026-12-27):
- Match only the key grid; keep Orb's voice/quote bar and visual identity.
- Apply the grid rules to all layouts; keep each language's character set.
- Symbol pages follow Gboard's structure too.
- Standard height matches Gboard; Compact/Tall scale relative to Standard.

## Measured Gboard reference (Redmi Note 10 Pro, Android 13, 1080x2400, 440 dpi = 2.75 px/dp)
- Side margin and horizontal gap: 12 px = 4.36 dp.
- Vertical gap: 27 px = 9.8 dp; letter key height 112 px = 40.6 dp; row pitch
  50.4 dp (138.6 px); bottom-row key height 115 px = 41.8 dp.
- Grid rules:
  - Each row uses a fixed column unit width; key spanning `w` columns has width
    `w * unit + (w - 1) * gap` (e.g. 1.5 columns = 148 px, 4 columns = 416 px).
  - Rows narrower than the layout's column count keep the same key width and
    are centered (English row 2 starts at x≈66 px).
  - Multi-column modifier weights: Shift 1.5, Backspace 1.5 when a shift key is
    present, Backspace 1.0 for caseless layouts (Persian row 3 is 10 letters +
    Backspace = 11 columns).
- Main layout columns: Latin 10 (rows 10 / 9 / 7 + Shift/Backspace = 10);
  Persian 11 (rows 11 / 11 / 10 + Backspace = 11).
- Persian primary rows match Gboard: row 1 `ضصثقفغعهخحج`, row 2
  `شسیبلاتنمکگ`, row 3 `ظطزژرذدپوچ` (includes `ژ` and places `چ` on row 3).
- Main bottom row (10 columns): `?123` 1.5, Emoji 1, Globe 1, Space 4, `.` 1,
  Enter 1.5. (Orb keeps its existing six-key bottom row for every language.)
- Symbol page 0 (`?123`): digits `1..0`; `@ # $ _ & - + ( ) /`;
  row 3 = `=\<` 1.5 + `* " ' : ; ! ?` + Backspace 1.5; bottom = `ABC` 1.5,
  comma 1, `1234` 1, Space 4, period 1, Enter 1.5.
- Extra symbols page 1: `~ \` | • √ π ÷ × § Δ`; `£ ¢ € ¥ ^ ° = { } \`;
  row 3 = `?123` 1.5 + `% © ® ™ ✓ [ ]` + Backspace 1.5; bottom = `ABC` 1.5,
  `<` 1, `1234` 1, Space 4, `>` 1, Enter 1.5.
- Numeric page: tall left column `+ - * /` spanning the 3 main rows at 1.5
  columns; numbers 1–9 in three columns sharing 7 columns (7/3 each); right
  column 1.5 columns with `%`, Space, Backspace; bottom = `ABC` 1.5, comma 1,
  `!?#` 4/3 (≈1.33), `0` 7/3, `=` ≈1.33, period 1, Enter 1.5.
- Localized digits/Persian punctuation remain language-appropriate on the
  symbol/numeric pages (e.g. Persian digits `۱۲۳۴۵۶۷۸۹۰`, `،`, `؟`, `«»`).
- Height modes: Standard uses measured Gboard metrics; Compact and Tall scale
  key heights/pitch around Standard while keeping the same horizontal grid.

## Non-goals
- No Gboard toolbar, fonts, key colors, icons, or theme styling.
- No removal of Orb's voice/quote bar, suggestion strip, dictation or language
  fan behaviors.
- No change to character sets, popups, swipe/suggestion/emoji/dictionary logic
  beyond the layout rows described above.

## Acceptance checks
- [x] Pure geometry unit tests assert Gboard pixel-equivalent dp rects at
  392.7 dp width (1080 px @ 440 dpi): Latin row 1 x=4.36..388.36 dp, 10 keys
  each ~34.47 dp with 4.36 dp gaps; row 2 9 keys centered at x≈24 dp; row 3
  Shift/Backspace 1.5 columns; bottom row `?123/Emoji/Globe/Space/./Enter`
  widths 1.5/1/1/4/1/1.5 columns; vertical positions match 40.6/41.8 dp key
  heights with 9.8 dp gaps.
- [x] Persian layout rows are 11/11/10+Backspace with all 32 Persian letters
  and Backspace width 1 column; no letter is lost (popups still cover Arabic/
  Urdu variants for shared languages).
- [x] Symbol page 0, page 1 and numeric page tests match Gboard row contents,
  labels/actions, multi-column weights, and page navigation (row3 toggle
  `=\<`↔`?123`; bottom `1234`↔`!?#`; ABC returns to letters).
- [x] Existing full JVM suite + `scripts/test-host-engine.sh` pass; lint has
  0 errors; debug/release APKs build.
- [x] Physical Redmi Note 10 Pro verification: English and Persian key
  rectangles match Gboard reference coordinates within ±2 px; Google search
  bar Enter remains Search; symbols pages render and switch like Gboard.

## Failure behavior
- Unknown languages keep the existing fallback English QWERTY layout.
- Missing/invalid glyphs never crash; all pages remain reachable from `?123`
  and back via `ABC`.

## Interfaces/contracts
- `KeyboardLayouts` continues to map all catalog languages and exposes `latin`,
  `arabic` (Gboard Persian rows), symbol rows/bottom rows and grid columns.
- New pure grid geometry module drives `TouchKeys` layout and tests.
- `KeyboardController` handles the third numeric symbol page without breaking
  existing symbols/space/enter/emoji flows.

## Verification (2026-12-27)
- `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease --console=plain` → BUILD SUCCESSFUL; 259 JVM tests (0 failures/errors), lint 0 errors / 37 warnings; debug and release APKs built.
- `scripts/test-host-engine.sh` → 259/259 tests pass, `NativeBridgeHostTest` 9/9.
- Physical Redmi Note 10 Pro (1080x2400, 440 dpi): captured Gboard reference screenshots for English, Persian, symbol pages and numeric keypad; installed the rebuilt release APK (same package/signature) and verified Orb with Orb voice bar kept:
  - Key grid rows align with Gboard within ≤1 px vertically (Orb borders 1711/1850/1988/2127 vs Gboard 1712/1850/1989/2128); row 1/2/3/bottom key center x positions match within ≤2 px; bottom padding set to 10.2 dp so the grid sits at the same bottom-anchored screen coordinates.
  - Persian main layout shows Gboard's 11/11/10 rows including ژ and چ, Backspace 1 column; English row 2 is centered with equal key widths; Shift/Backspace are 1.5 columns.
  - Symbol pages 0/1 and numeric keypad render and navigate (`?123` → symbols, `\<` ↔ `?123`, `12\n34` ↔ `!?#`, `ABC` returns to letters); tapping `1`, `+`, `2` in the numeric page inserted `1+2` into the focused field and cleared back to letters.
  - Google search bar Enter still shows the Search magnifier; Gboard's temporary Persian language added during reference capture was removed and Orb restored as default IME with Persian active.
- Android 15/16 IME edge-to-edge: API 35+ pads the keyboard above the gesture/navigation bar (`navigationBarsPadding`) so bottom-row keys stay out of the system Back gesture zone; verified in the API 30/35/36 emulator matrix.
