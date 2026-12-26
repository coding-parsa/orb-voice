# Store assets checklist

Screenshots and graphics are captured/exported on the owner's machine; this
checklist lists exactly what each console needs. Capture from the
production-signed release build (not debug), with a clean status bar
(`adb shell settings put global sysui_demo_allowed 1` + demo mode) and no
personal data or notifications visible.

## App icon (all stores)
- [ ] 512×512 PNG (32-bit, under 1 MB), full-bleed square, no rounded corners
      baked in (store masks it). Source: `assets/logo.png`.
- [ ] Launcher/adaptive icons unchanged in the APK.

## Google Play
- [ ] **App icon:** 512×512 32-bit PNG, ≤ 1 MB.
- [ ] **Feature graphic:** 1024×500 JPEG or 24-bit PNG (no transparency),
      Orb/Aurora theme, wordmark + tagline "Speak. Or type." + mic/keyboard art.
- [ ] **Phone screenshots:** 2–8 images, 16:9 or 9:16, 1080×1920 portrait
      preferred (PNG/JPEG, min 320 px, max 3840 px).
- [ ] **Optional 7"/10" tablet screenshots:** 1080×1920 or 1920×1080 each.
- [ ] **Short description / full description / title** copied from `listing.md`
      (en and optionally fa).
- [ ] **Privacy policy URL** (hosted `privacy-policy.md`) and support email.
- [ ] **App access instructions** for reviewers: no login; enable Orb in
      keyboard settings, download a pack in Models, test in practice field.
- [ ] **Data safety** form from `data-safety.md`; content rating and ads
      declaration completed.

## Myket
- [ ] Icon 512×512 PNG.
- [ ] At least 2 portrait screenshots (1080×1920 PNG/JPEG); 4–6 recommended.
- [ ] Title, short description and full description (Persian) from
      `listing.md`; changelog text.
- [ ] Category: ابزارها; privacy policy URL; APK `orb-voice-vX.Y.Z.apk`.

## Cafe Bazaar
- [ ] Icon 512×512 PNG.
- [ ] At least 2 portrait screenshots (1080×1920 PNG/JPEG); 4–6 recommended.
      Landscape screenshots/video optional.
- [ ] Title, short description and full description (Persian) from
      `listing.md`; changelog text.
- [ ] Category: ابزار کاربردی; privacy policy URL; APK `orb-voice-vX.Y.Z.apk`
      (same file as Myket).

## Required screenshot scenes (minimum set)
- [ ] Home (dark) with setup checklist and practice field.
- [ ] Keyboard idle (dark Orb theme) with voice bar and quote.
- [ ] Keyboard recording with live Persian transcript (voice dictation).
- [ ] Typing with suggestion strip enabled (English or Persian, "Maybe:" hint).
- [ ] Emoji panel with Persian search or categories.
- [ ] Settings → Keyboard appearance: live theme preview + swatches
      (Aurora/Orb, Warm Sand camel, Porcelain, Nature Meadow or Aquarium).
- [ ] Models tab: installed pack + language pinning picker.
- [ ] Settings → App language (فارسی / English) or a quote slide.
