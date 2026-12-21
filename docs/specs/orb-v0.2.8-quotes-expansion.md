# Orb v0.2.8 — Remove Cursor/Clipboard Toolbar, Heavy Quote Decks

## Summary
Remove the redundant cursor/clipboard buttons from the voice bar (system text
selection/copy/paste and finger cursor dragging cover the need) and replace the
poetic/clichéd quote decks with large prose/aphorism decks: ~4,200 verified
public-domain philosopher quotes in English and 490 curated heavy Persian prose
quotes/translations with no poetry or unknown-attribution entries.

## Removed
- Left/right cursor arrows, clipboard icon, and the in-keyboard
  Copy/Cut/Paste/Select-all strip. Suggestion/quote text now uses the whole
  voice-bar width.

## Quote data
- Per-language plain-text decks `assets/keyboard/quotes/<lang>.txt`
  (`text<US>author` per line), loaded lazily per active keyboard language.
- English: **4,222** quotes from *Sagius Philosopher Quotes*
  (`gmalmeida/philosopher-quotes`, CC-BY 4.0), public-domain authors who died
  ≤1955, filtered to ≤170 chars, deduplicated and deterministically shuffled.
- Persian: **490** prose/translation aphorisms from
  `nassimjp/pashto-quotes-dataset` (MIT), filtered to remove poetry (Hafez,
  Saadi, Rumi, Khayyam, Ferdowsi…), Pashto text, unknown authors and
  self-help/business clichés; keeps Nietzsche, Schopenhauer, Goethe, Tolstoy,
  Dostoevsky, Camus, Sartre, Freud, Jung, Yalom, Rollo May, Marcus Aurelius,
  Seneca, Socrates, Plato, Spinoza, Bacon, Montaigne, etc.
- Other language decks trimmed to prose/proverb/aphorism only (no classical
  poems/haiku/ghazals).
- Adaptive quote typography: 2–3 lines with 10–13 sp scaling inside a 50 dp
  block; wider text area after removing the tools.
- Attribution added to `NOTICE`, `assets/licenses/NOTICE.txt` and bundled
  `res/raw/notices.txt`.

## Honest limit
Getting 5,000–10,000 genuinely high-quality, non-duplicate, legally clean,
properly attributed quotes per language is not available from public-domain
sources; filling with machine-generated paraphrases/misattributions would
recreate the cliché problem. English is nearly 5k with a verified dataset;
Persian is ~490 heavy prose lines (27× the previous 18). Further growth needs
curated/translated input.

## Acceptance checks
- [x] Cursor/clipboard toolbar removed from keyboard UI.
- [x] QuoteCatalog lazy per-language `.txt` loader + malformed-line safety.
- [x] English deck >=4,000; Persian >=400 prose-only, no Hafez/Saadi/Rumi lines;
      all 20 languages >=4.
- [x] JVM + host tests, lint, script tests, APK verification.
- [x] Physical phone: no tools row, Persian Nietzsche/Schopenhauer quotes and
      English Porphyry/Einstein quotes render/fit correctly.
