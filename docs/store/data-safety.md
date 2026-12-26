# Data safety & privacy questionnaire answers

Facts verified from `app/src/main/AndroidManifest.xml`, `README.md` (Privacy)
and the release build (`scripts/verify-apk.sh` confirms permissions).

## Google Play — Data safety form

- **Does your app collect or share any of the required user data types?**
  **No.** No data is collected or shared with the developer or third parties.
- **Is all of the user data collected by your app encrypted in transit?**
  No user data is collected; all network traffic is HTTPS
  (`usesCleartextTraffic="false"`) for model downloads. (If the form requires an
  answer: yes, traffic is encrypted in transit.)
- **Do you provide a way for users to request that their data is deleted?**
  No developer-held data exists; users can delete all local data in-app
  (Settings → Remove all models) or by uninstalling the app.
- **Data types — none collected, none shared:**
  - Microphone / voice: audio is captured only while the user is dictating,
    processed in memory on-device by TinyASR, never stored or transmitted →
    ephemeral on-device processing, not collected.
  - Files/photos: custom keyboard background is read only from the URI chosen
    via Android Photo Picker, never uploaded or copied off-device.
  - App activity / diagnostics / device IDs: none. No analytics, telemetry,
    crash reporting, advertising SDK or account system.
- **Data usage and handling:** touch typing, personal word/bigram learning,
  settings, emoji recents and downloaded models stay in app-private storage.
  Android backup is disabled (`allowBackup="false"`, data extraction rules).
- **Security practices:** no accounts; data is not transferred off-device;
  model archives are verified by pinned size + SHA-256 and HTTPS.
- **Families policy / ads:** not directed to children; no advertising
  (Ads declaration: **No**); no in-app purchases.
- **App access:** no login required; all app features are accessible after
  enabling the Orb keyboard and downloading a model pack. Provide reviewer
  notes: `Settings → Enable Orb keyboard → Switch to Orb keyboard`, download a
  model in **Models**, then test dictation/typing in the in-app practice field.
- **Content rating (IARC questionnaire):** Everyone / PEGI 3; no violence,
  sexual content, profanity, controlled substances, gambling, user-generated
  content, location sharing, personal information sharing or digital purchases.
- **Privacy policy URL:** required — host `docs/store/privacy-policy.md` at a
  public URL and paste it into the Play Console:
  https://coding-parsa.github.io/orb-voice/store/privacy-policy.html
- **Target audience:** 13+ / general productivity users (not a children's app).

### Permissions disclosure (Play)

| Permission | Why |
| --- | --- |
| `RECORD_AUDIO` | Voice dictation while the user holds/taps the voice bar; processed in memory, never stored or sent. |
| `INTERNET` | Download official TinyASR model packs chosen by the user from pinned HTTPS GitHub URLs. |
| `ACCESS_NETWORK_STATE` | Let Android `DownloadManager` report download state/progress. |

No storage, location, contacts, camera, accessibility, overlay or package-query
permissions. No AccessibilityService, `SYSTEM_ALERT_WINDOW` or overlay service.

## Myket — privacy / content answers

- Data collection: **none**; no account, no ads, no analytics, no third-party
  tracking SDK.
- Permissions: microphone (dictation processed only in memory on-device),
  internet + network state (downloading official model packs over HTTPS only).
- Data storage: settings, personal keyboard learning, emoji recents and
  installed models stay in private app storage; removed on uninstall;
  background photo read locally via Android Photo Picker; backup disabled.
- Advertisements: **no**. In-app purchases: **no**. User-generated content: **no**.
- Age rating: all ages / everyone.
- Privacy policy URL: host `docs/store/privacy-policy.md` and paste the public
  URL in the Myket panel:
  https://coding-parsa.github.io/orb-voice/store/privacy-policy.html
- Permissions explanation text (for the panel): «میکروفون فقط هنگام دیکته و
  برای پردازش در حافظه روی دستگاه استفاده می‌شود؛ اینترنت تنها برای دانلود
  بسته‌های رسمی مدل گفتار است.»

## Cafe Bazaar — privacy / content answers

- Data collection/sharing: **none**; no cloud processing, no ads, no analytics,
  no user accounts.
- Permissions: `RECORD_AUDIO` (in-memory dictation), `INTERNET` +
  `ACCESS_NETWORK_STATE` (model downloads from HTTPS only).
- Sensitive permissions / restricted services: none (no accessibility, overlay,
  background location, contacts, SMS or call logs).
- Content: keyboard utility, no user-generated content, no purchases, all ages.
- Privacy policy URL: host `docs/store/privacy-policy.md` and paste the public
  URL in the Bazaar panel:
  https://coding-parsa.github.io/orb-voice/store/privacy-policy.html
- Reviewer notes: no login; enable Orb from Android input method settings, open
  Models to download a language pack (e.g. English or Persian), then test voice
  and touch typing in the practice field.
