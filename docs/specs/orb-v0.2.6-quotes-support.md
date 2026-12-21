# Orb v0.2.6 — Idle Quotes, Minimal Transitions & Optional Support

## Summary
Use the previously-empty idle voice-bar slot for a calm multilingual quote
slideshow with varied minimal transitions, plus an infrequent optional support
slide after every 50 quotes linking to a Support screen with public donation
addresses (no ads, no tracking, no network calls).

## Goal
- Original-language quotes matched to the active keyboard language (20 curated
  language decks; aliases for ar-*, zh-*/yue, ja-*; no wrong-language fallback).
- Slow rotation (~8 s per quote) with 24 distinct procedural minimal Canvas
  transitions (lightning, fire, wind, rain, snow, ripple, wave, aurora,
  stardust, petals, pixels, smoke, comet, prism, ink, confetti, bubbles,
  feathers, circuit, sand, leaves, bloom, orbits, shimmer); consecutive slides
  never repeat the same effect.
- Show a warm support message every 50 quote slides (persisted counter), tappable
  to open a Support screen with copyable Tron/BNB/Ethereum/Bitcoin addresses.
- Settings toggle `Quotes & support` (default on) to disable the whole slot.
- Keep everything offline, private, ad-free and GPL-compliant.

## Non-goals
- No ad SDK, analytics, donation tracking or network request on slide display.
- No auto-send / no wallet integration; only public addresses and copy buttons.

## Implementation
- `keyboard/Quotes.kt`: `Quote`, `QuoteCatalog`, `QuoteEffect` (24), and
  `QuoteTransitionRules` (SUPPORT_EVERY=50, 8 s/10 s timers, 900 ms transition,
  non-repeating effect selection).
- `assets/keyboard/quotes.json`: 163 quotes across en, fa, ar, tr, es, fr, de,
  ru, it, pt, zh, ja, ko, hi, ur, he, nl, pl, uk, id.
- `ui/ime/QuoteTransitions.kt`: procedural Canvas effects (no external assets).
- `ui/ime/QuoteSlideshow.kt`: rotation loop, persisted count via
  `KeyboardRecentsStore`, `AnimatedContent` fade/scale + effect overlay, RTL
  text alignment, support slide tap callback.
- `ui/app/SupportScreen.kt` + `data/SupportInfo.kt`: support page and owner's
  public addresses; Settings card + `TAB_SUPPORT`.
- `SettingsRules/SettingsStore`: `quotesEnabled` pref (`keyboard_quotes`).

## Acceptance checks
- [x] Quote catalog tests: 163 quotes, 20 languages, original-script samples,
      aliases, malformed JSON safety.
- [x] Transition tests: 24 effects, no consecutive repetition, timers and
      support-every-50 rule.
- [x] SupportInfo tests: four addresses and explicit TRC-20/BEP-20/ERC-20/BTC
      labels (shared EVM address shown for BNB and Ethereum).
- [x] All JVM + host-engine tests, lint, script tests, APK static verification.
- [x] Physical phone pass on v0.2.7 (Redmi Note 10 Pro, Android 13): EN/FA
      quotes and RTL, rotation with bubbles transition observed, Support screen
      addresses/copy and top inset fixed. Support slide after 50 quotes remains
      unit-tested (not waited 50 slides physically).
