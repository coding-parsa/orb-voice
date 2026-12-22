# Orb v0.3.2 — Multilingual Quote Content Pass

## Summary
Substantial content overhaul of the offline quote decks: every one of the 72
canonical keyboard languages now has its own deck (previously only 20 existed),
and the major languages were expanded from a handful of quotes to hundreds or
thousands of curated, attributable aphorisms. Corrupt/hybrid rows and
poetry/self-help filler were removed, authors were localized per language, and
all decks were deduplicated, length-checked, BiDi-cleaned and deterministically
shuffled.

## Sources and processing
- **English (10,051):** curated Sagius Philosopher Quotes (CC BY 4.0,
  public-domain authors) filtered for modern readable length/archaic wording,
  plus reputable-author historical quotes from `m-ric/english_historical_quotes`
  (MIT). Profanity, URLs, fragments and low-credibility celebrity authors are
  filtered out; deduped and shuffled.
- **Deutsch / Español / Italiano:** additional sourced, cited, rights-cleared
  records from INNER ATLAS — Wikiquote quotation corpus (CC BY-SA 4.0;
  attributed to Wikiquote contributors/INNER ATLAS), plus selected translated
  core quotes.
- **Français / Português:** Sagius parallel curator translations (CC BY 4.0)
  plus selected translated core quotes.
- **فارسی:** existing curated Persian prose + filtered MaralGPT Persian quotes
  (MIT) + curated core quotes translated into Persian (Google Translate,
  filtered, punctuation-normalized, author names localized). Poetry, unknown
  authors and self-help/business clichés remain excluded; corrupted hybrid
  rows fixed.
- **All other keyboard languages (72 canonical codes):** translated selected
  core quotes (Sagius/m-ric) with localized author names, length/script checks,
  punctuation cleanup, dedupe and shuffle. Major languages receive thousands of
  quotes; smaller/minority keyboards receive at least hundreds so every
  keyboard language shows content in its own language instead of being empty.

## Quality rules
- Clean modern complete sentences (25–175 chars), no literal escapes/URLs,
  no profanity; de-duplicated by normalized text.
- Native-script check for non-Latin languages (reject leftover English-heavy
  translations); RTL punctuation normalized (`؟ ، ؛`); outer quotes stripped.
- Contains no Persian poetry/ghazal clichés and no hybrid-Latin corrupt rows.
- Attribution: each line is `text<US>author`; author names are localized per
  target language for translated core quotes and preserved native for sourced
  native decks.
- Full source/licence/attribution notes updated in `NOTICE`,
  `assets/licenses/NOTICE.txt` and bundled `res/raw/notices.txt`.

## Acceptance checks
- [x] All 72 canonical keyboard languages resolve to a non-empty deck (140,683 quotes total).
- [x] English 10,051, Persian 5,403, Spanish 12,391, German 7,102,
      Portuguese 5,611, French 5,236, Italian 5,061; 13 more major decks
      ~4.6-5k; all 52 additional decks 374-500; every line `text<US>author` valid.
- [x] No hybrid-Latin/literal-escape artifacts in Persian deck; poetry and
      self-help clichés removed; Latin filtered from all non-Latin decks.
- [x] JVM (232) + host tests, lint, script tests, APK verification pass.
- [ ] Physical phone smoke test: v0.3.2 installed via adb, visual smoke was
      blocked by the phone PIN lock screen (UI unchanged from v0.3.1; decks
      covered by automated 72-language tests).
