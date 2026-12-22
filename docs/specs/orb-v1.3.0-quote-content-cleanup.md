# Orb v1.3.0 — Final Quote Content Cleanup

## Summary
Owner feedback on the offline quote decks: remove Prophet Muhammad and
religious figures/content generally, and fix badly translated (especially
Persian) quotes. v1.3.0 (versionCode 21) performs a full content audit and
cleanup across all 72 keyboard-language quote decks, reducing the catalog from
**140,683** to **125,711** curated quotes.

## Requirements / acceptance checks
1. **No religious figures or religious/preachy quote content**
   - Author blocklist across all 72 decks for prophets/founders/theologians/
     saints/mystics/spiritual teachers (Prophet Muhammad, Jesus, Buddha, Rumi,
     Khalil Gibran, Thomas Aquinas, Augustine, Mother Teresa, Dalai Lama, Lao
     Tzu, Meister Eckhart, Al-Ghazali, Maimonides, Patanjali, Nagarjuna,
     Bodhidharma, Dogen, Swami Vivekananda, Ramana Maharshi, Ramakrishna,
     Krishnamurti, Blavatsky, Rudolf Steiner, Swedenborg, Böhme, Calvin,
     Martin Luther, Merton/Bonhoeffer/Tillich/C.S. Lewis, John Henry Newman,
     etc.), including localized script variants (Persian/Arabic/Cyrillic/CJK/
     Indic/SE-Asian forms) and avoiding false positives (Saint-Exupéry,
     Alexander Pope, Christian Wolff, David Hume/Thoreau, etc.).
   - Content filters per history/language/script remove quotes containing
     God/gods/Allah/Lord, prayer/worship, church/mosque/temple, scripture
     (Bible/Quran/Torah/Gospel/Hadith), clergy, heaven/hell, sin/salvation,
     resurrection/baptism, faith/spiritual/religion/religious, clergy and
     related terms in the major languages/scripts; ambiguous terms handled with
     word/letter boundaries (e.g. Persian روحیه/موسیقی/شهادت kept, while
     خدا/خداوند/موسی/دین/مذهب/مقدس blocked; Chinese/Japanese/Korean/Thai use
     substring-safe term lists).
   - Removed across all decks: **5,340** quotes by blocked religious authors +
     **8,425** quotes with religious/preachy wording.
2. **No badly translated or unintelligible quotes**
   - Persian deck (the owner's language) received a complete line-by-line
     naturalness review over all remaining quotes, in 8 review chunks, culling
     **1,207** additional awkward/nonsensical machine translations,
     mistranslated idioms and broken Persian sentences (5,403 -> 3,560).
   - Regression samples of previously nonsensical lines are asserted absent in
     `QuoteCatalogTest`.
3. **Counts and quality gates**
   - All 72 decks remain present and non-trivial: total **125,711**.
   - English 8,625; Persian 3,560; Spanish 11,441; German 6,320; Portuguese
     4,990; French 4,650; Arabic 4,603; Turkish 4,542; Russian 4,547; Ukrainian
     4,652; Chinese 4,236; Japanese 4,573; Korean 4,423; Hindi 4,222; Urdu
     4,486; Hebrew 4,826; Dutch 4,516; Polish 4,576; Indonesian 4,306;
     remaining minor decks 345–500 each.
   - `QuoteCatalogTest` thresholds updated and new test asserts no banned
     religious authors remain in any of the 72 decks, no religious terminology
     remains in English/Persian, and removed nonsense translations stay gone.
   - No poetry restored, no Latin fragments in Persian, line format/BiDi/IDs/
     shuffle unchanged.

## Implementation notes
- Programmatic filter script applied to all `assets/keyboard/quotes/*.txt`;
  original deck sources/licences unchanged (see `NOTICE`).
- Persian review carried out against the filtered 5,020-quote set by eight
  independent review passes with conservative criteria (bad translation,
  religious/preachy, poetry/cliché, offensive/mismatched attribution).
- `NOTICE`, `assets/licenses/NOTICE.txt` and `res/raw/notices.txt` updated with
  the v1.3.0 curation note.

## Verification (2026-12-22)
- `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
  :app:assembleDebugAndroidTest :app:assembleRelease :app:bundleRelease`
  passes: **250 JVM tests, 0 failures, 0 errors** (9 native skipped without host
  lib); host-engine run **250/250, 0 skipped** (`NativeBridgeHostTest` 9/9);
  Android lint **0 errors / 30 warnings**.
- Script tests: `test_gen_catalog.py` 13, `test_keyboard_data.py` 3,
  `test_check_apk_16k.py` 15 pass.
- `scripts/verify-apk.sh` passes debug + release APKs (1.3.0, code 21, dual ABI,
  16 KB alignment, v1+v2+v3, only expected permissions); `jarsigner` verifies
  the AAB.
- Artifacts:
  - Release APK: **12,581,530 bytes**, SHA-256
    `214c0acfe5b90f26d91a22056dc81aa974419e8fc9fb5150867932aceb40d0ca`
  - Debug APK: **24,453,803 bytes**, SHA-256
    `b54c45fb1673b211bf62fd95ba3eaa6ab4faced6c5936fea17451be0ef506f1d`
  - Play AAB: **14,880,747 bytes**, SHA-256
    `c03b54eed8bcda7b22252a881d74edd8a9d4e25a2f65dc259f53e6f343e11809`
- **Physical phone:** v1.3.0 release APK installed successfully via adb on the
  Redmi Note 10 Pro (Android 13, versionCode 21). On-device visual quote smoke
  was blocked this round because the phone locked on its PIN screen. Content is
  covered by the 250 JVM/host tests, 72-deck audits and in-app deck reads.
