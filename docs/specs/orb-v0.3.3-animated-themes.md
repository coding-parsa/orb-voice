# Orb v0.3.3 — 30 Animated Keyboard Themes, Mic-Box Scenes & Theme-Matched Key Sounds

## Summary
Turn the microphone box (the full-width voice/quote surface) and the whole
keyboard into a living, theme-driven scene. Ship **30 animated themes** with
the default **Orb Signature** as the flagship, 24 new illustrated themes, and
the 6 legacype keys upgraded with animated scenes. Every theme paints an
animated backdrop with its own palette, a dedicated scene inside the microphone
box, ambient elements visible through translucent keys across the keyboard, and
a matching short key sound synthesized locally (no external audio assets).

## Themes (30)
Legacy keys preserved and upgraded: **Orb** (signature cosmic aurora + glowing
orb + orbit rings), **Ink** (ink wash/brush strokes/red seal), **Porcelain**
(blue porcelain waves/blossoms), **Midnight Blue** (moon/stars/shooting star),
**Warm Sand** (desert sunset, dunes, walking camel), **High Contrast**
(accessible crisp moving bands/rings).
New scenes: **Nature Meadow** (sun, clouds, hills, grass, grazing/walking cows,
butterflies), **Campfire** (forest pines, flickering flames, logs, rising
embers, smoke; side flames in mic box), **Aquarium** (light rays, sand,
swaying seaweed, swimming colorful fish, bubbles; water/fish spill behind the
translucent keys), **City Traffic** (skyline windows, street lights, scrolling
road dashes, driving cars), **Cozy Cat** (jumping cat chasing a butterfly,
yarn ball, drifting paw prints), **Rainy Window** (clouds, rain streaks,
sliding droplets, ripples, occasional lightning), **Autumn Leaves** (branch,
swirling leaves, wind streaks), **Cherry Blossom** (branch, blossoms, petals,
mountains), **Deep Ocean** (god rays, pulsing jellyfish, fish silhouettes,
bubbles), **Galaxy** (nebula glows, ringed planet, shooting star, orbit
particles), **Northern Lights** (aurora ribbons, mountains, stars), **Firefly
Forest** (pines, grass, drifting glowing fireflies), **Winter Snow** (snowy
hills, snow-capped pines, cozy cabin/smoke, falling snowflakes), **Zen Koi Pond**
(sand ripples, pond, circling koi, lily pad, bamboo, drifting leaf), **Beach
Waves** (sun, animated waves, sand, palm, gulls), **Coffee Break** (ceramic cup,
rising steam, floating beans, bokeh), **Neon Cyberpunk** (neon sun,
perspective scrolling grid, glints), **Candy Clouds** (pastel clouds, rainbow,
floating hearts/stars), **Tropical Jungle** (waterfall, giant swaying leaves,
vines, bird, fireflies), **Volcano Lava** (volcano, smoke, flowing lava bands,
sparks/bubbles), **Circuit Pulse** (PCB traces, travelling pulses, chip
outline), **Floating Lanterns** (rising glowing sky lanterns, twilight hills),
**Meditation Mandala** (rotating breathing mandala, petals/rings, particles),
**Dawn Birds** (dawn gradient, sun, hills, flapping flock).

## Rendering architecture
- `KeyboardThemeSpecs` defines per-theme `KeyboardPalette` (10 colour slots),
  preview colours and sound resource mapping; `buildPalette` now delegates to it.
- `KeyboardThemeScene.kt` draws procedural vector scenes in Compose Canvas driven
  by a shared 24 s `InfiniteTransition` clock (`rememberThemeTime`), passed as a
  state lambda read inside draw lambdas (draw invalidation, not full UI
  recomposition). Scene geometry scales from width (`unit = width / 360`) so the
  same scene works in the 88–92 dp microphone box and the full keyboard backdrop.
- `MicBoxThemeScene` paints the rounded microphone box scene (base gradient,
  artwork, readability scrim, subtle glass sheen) underneath quote transitions
  and centered text. Recents pressed/recording/loading states still add accent
  tint + border.
- `KeyboardThemeBackdrop` paints ambient scene elements across the whole
  keyboard behind keys (fish in Aquarium swim between keys, cars drive behind
  City keys, leaves/petals/snow/rays/lanterns/fireflies span the board, etc.).
  Keys use 76% translucent fills for every scene theme except High Contrast so
  the backdrop shows through; Scene alpha is reduced when the user overrides the
  background with Gradient/Photo.
- Legacy `KeyboardBackgroundMode` (Theme/Gradient/Photo) is preserved.

## Theme-matched key sounds
- 30 short mono 22.05 kHz 16-bit WAVs (`res/raw/theme_<key>.wav`, ~153 KB total)
  were synthesized locally for the themes: Orb chime, Ink brush tap, Porcelain
  glass, Midnight bell, Sand wood, Contrast tick, Meadow marimba, Campfire
  crackle, Aquarium droplet, City tick/click, Cat mrrp, Rain plink, Autumn
  rustle, Sakura bell, Ocean bubble, Galaxy pluck, Aurora pad, Firefly ping,
  Snow hush, Zen bamboo, Beach wave pop, Coffee ceramic tap, Neon blip, Candy
  pop, Jungle marimba, Lava bloop, Circuit beep, Lantern chime, Mandala singing
  bowl, Birds chirp.
- `OrbImeService` loads all sounds once in a `SoundPool` (sonification usage)
  and `ImeController.onTypingFeedback()` passes the active `keyboardTheme` to
  `keySoundFeedback`; playback respects Ringing/Normal ringer mode. Setting
  subtitle now says "Play the active theme's key sound while typing (silent
  mode is respected)." Key sound remains OFF by default.

## Settings UI
- Keyboard appearance → Theme now shows a **live animated preview** of the
  selected theme (`KeyboardThemePreview`, same mic-box scene) plus horizontally
  scrollable theme chips with a gradient swatch dot per theme. Theme labels
  localized for all 7 app locales.

## Acceptance checks
- [x] 30 unique animated themes exist; ORB default; fromKey round-trips.
- [x] Each theme has its own palette, mic-box scene, keyboard backdrop scene
      and a locally generated sound WAV (tests check all 30 files exist).
- [x] Settings shows live preview + swatch chips; key sound subtitle updated.
- [x] JVM (234) + host tests, lint, script tests, APK verification pass.
- [x] Release v0.3.3 installed via adb on Redmi Note 10 Pro (versionCode 16);
      visual on-device smoke was blocked by the phone PIN lock screen.
