# Orb v0.1.1 — real-device test checklist

> **Status: automated emulator runtime checks pass; physical-phone checks not yet executed.**
> No physical Android phone is attached to the build environment that produced
> `v0.1.1`. CI run
> [`50782504093`](https://github.com/coding-parsa/orb-voice/actions/runs/50782504093)
> passed install, Home UI, packaged JNI transcription and the IME flow
> (keyboard render, language fan open/collapse, language switching, dictation
> start/stop) on headless API 35 (`arm64-v8a`, 4 KB pages), API 36 (`arm64-v8a`,
> 16 KB pages) and API 30 (`armeabi-v7a`, 4 KB pages) emulators with `-no-audio`.
> Everything below remains an **owner check** on a physical phone — especially
> real speech through the microphone, text insertion in other apps, haptics,
> rotation/split-screen and persistence across reboot.

Use this checklist on at least one ARM Android 8.0+ phone before treating the
pre-release as production-ready. Copy the results table into the release notes
or open an issue with failures.

## What you need

- An **ARM** Android phone (`arm64-v8a` or `armeabi-v7a`) running **Android 8.0
  (API 26) or newer** (the APK contains both `lib/arm64-v8a` and
  `lib/armeabi-v7a`, plus no other ABIs; x86 phones are not supported).
- About 14 MB of free space for the app, plus roughly 40 MB per installed model
  pack and 2.2 MB for the Silero VAD model.
- A working microphone and an internet connection for the initial download.
- The release asset `orb-voice-v0.1.1-debug.apk` from the GitHub Releases page
  and its SHA-256 value from the release notes.

## 0. Verify the download

```bash
sha256sum orb-voice-v0.1.1-debug.apk
```

- [ ] The SHA-256 matches `ce216d84e9c181f4f1589bc7d0ff7835adddc03254a84db1e0c3c150a3249475`
      (13,976,293 bytes) published in the `v0.1.1` release notes.

## 1. Install and launch

- [ ] Allow installing unknown apps for the file manager / browser used to
      open the APK, then install it. (Android may warn that the APK was built
      for older app versions or is debug-signed; this pre-release is a debug
      build and installs as `io.github.codingparsa.orb.debug`, labelled "Orb".)
- [ ] Launch **Orb**. The Home tab opens with the brand header, the
      "Private voice typing" hero, the "Powered by TinyASR" card and the
      "Set up Orb" checklist (0 of 4 ready on a fresh install).
- [ ] No crash on launch; the app icon shows the Orb mark.
- [ ] App info shows only these permissions requested by Orb: Microphone,
      Network (no accessibility, overlay, contacts, storage or location).

## 2. Download the first model and VAD

- [ ] On Home, the "Start with English" card offers
      `Start with English · 33.4 MB`.
- [ ] Tap it: the download starts. Progress updates from 0% to 100%; after
      100% the state shows "Verifying checksum and unpacking…" and then the
      language becomes active (`EN`) and the card disappears.
- [ ] The Silero VAD helper also downloads automatically with the first pack
      (Models tab shows "Silero voice activity detector · 1.9 MB —
      Ready for offline dictation.").
- [ ] During the download, lock the phone or switch apps for ~30 seconds and
      come back: the download continues or resumes, not stuck.
- [ ] Start another pack download (e.g. French & German), then tap **Cancel**
      mid-download. It returns to "Not installed" and no partial file is left
      on disk (`adb shell run-as io.github.codingparsa.orb.debug ls -R files/models`).
- [ ] Turn on airplane mode mid-download: the card shows a readable error
      with **Retry** (never a crash). Turn airplane mode off and tap Retry.
- [ ] (Optional, debug) Simulate a corrupt download by using a flaky proxy or
      editing the file in app storage; verification must fail and the partial
      file must be removed rather than installed.

## 3. Enable the keyboard and microphone

- [ ] Home checklist → **Microphone permission**: if denied, the step stays
      open. Tap **Grant** and allow the microphone. The step turns green
      ("Allowed. Audio is processed in memory and never saved.").
- [ ] Home checklist → **Enable Orb keyboard**: opens the system Input method
      screen. Enable **Orb Voice**. Back in Orb the step turns green.
- [ ] Home checklist → **Switch to Orb keyboard**: opens the system keyboard
      picker. Select **Orb Voice**. The step turns green, and 4 of 4 shows
      ready once a model is installed.
- [ ] Open the Practice field in Orb: the Orb keyboard appears with a round
      mic orb, the active language chip (`EN`) at its top-right and the hint
      `Tap to speak · English`.

## 4. Basic dictation (do this in at least two different apps)

Test in the Orb Practice field **and** at least two of: Notes/Keep, Messages,
Gmail, a browser text field, a search box.

- [ ] Tap the orb once: the orb glows/pulses with your voice, the hint
      changes to `Listening… Tap to finish`, and a transcript pill appears
      above the orb while live text is composed into the focused field.
- [ ] Speak: "Hello, this is Orb typing for me."
- [ ] Tap the orb again: capture stops, the text is finalized in place of the
      partial composing text, composing ends, and the banner `Inserted` shows
      briefly. The keyboard returns to idle.
- [ ] Punctuation and capitalization from the engine are kept.
- [ ] Insert at different cursor positions in existing text:
      - at the start, before a letter → no leading space;
      - after a word without trailing space → one leading space is added;
      - after an existing trailing space → no double space;
      - after `(` or an opening quote → no leading space;
      - in the middle of text before another word/punctuation → a trailing
        space is added only when needed;
      - empty field → no leading/trailing spaces.
- [ ] Non-Latin/punctuation check (optional, e.g. with a Chinese or Japanese
      pack): `join` words are attached without inserted spaces.
- [ ] Speak nothing / stay silent for the whole capture and stop: no crash,
      no leftover composing text.

## 5. Auto-stop, haptics and theme

- [ ] Settings → Recording → choose **30 s**. Record continuously past 30
      seconds: capture auto-stops and finalizes normally (`Inserted`). Repeat
      with **120 s** (or inspect 60 s default).
- [ ] Settings → Recording → toggle **Haptic feedback** off, then on. With a
      keyboard open, starting/stopping dictation and switching language should
      buzz only while enabled (keyboard haptics also depend on the system
      "Touch feedback" setting and device motor).
- [ ] Settings → Appearance → try **Light**, **Dark** and **System**. The app
      and the Orb keyboard swap palette on the next keyboard open, including
      the status/navigation bar icons.
- [ ] With the keyboard open in any app, press **Back**: if the language fan
      is open it collapses; otherwise Android hides the keyboard.

## 6. Language fan

You need at least two installed packs that provide at least 3–5 languages
(for example `en-ru-uk` gives English, Russian, Ukrainian, and `fr-de` or
`es-it-pt` adds more).

- [ ] Pin languages in Settings → Language fan or a pack's detail sheet in
      Models. Pin up to five; the 6th pin is refused with the max-5 message.
- [ ] Tap the language chip above the orb: pinned language circles plus the
      dark settings circle fan out on an arc above the orb. The active language
      has a highlighted ring; circles stay inside the screen width.
- [ ] Tap a non-active language circle: it becomes active, the arc collapses,
      and the chip shows the new short code. The hint updates
      (`Tap to speak · <Language>`).
- [ ] Tap the **settings** circle (gear): the Orb app opens on the **Settings** tab.
- [ ] With the arc open, tap the chip again, a scrim area, or the orb: the arc
      collapses and no recording starts.
- [ ] While recording, the language circles are not shown and the chip cannot
      open the arc.
- [ ] Unpin a language in Settings: it disappears from the fan. Pin/unpin at 5
      (full) and 0 (empty) pinned states.
- [ ] Orient the phone to landscape (if you use landscape apps) or use a
      narrow/split-screen window: the 5 language circles + settings circle
      still fit on the arc without clipping.

## 7. Field and keyboard lifecycle while recording

- [ ] Start recording in a text field, then tap another text field with the
      finger: recording finalizes/cancels as designed; text is not pasted into
      the wrong field. No crash.
- [ ] Start recording, then close/hide the keyboard (Back) before stopping:
      Orb stops and finalizes. If the original field is still the active input
      connection, the text lands there; otherwise the window hides and the
      final text is copied to the clipboard (paste it somewhere to verify).
- [ ] Start recording, press Home/Recents to leave the app, then return:
      final text is copied to the clipboard when the original field is gone
      (no wrong-field insertion).
- [ ] Start recording and move the cursor inside the field (where the app
      allows it): the transcript is committed safely to the original span or
      composing is cancelled; the field is never corrupted.
- [ ] Start recording, then turn the screen off / lock the phone. Unlock and
      return: the keyboard recovers to idle with no crash or stuck composing
      text.
- [ ] Trigger an incoming call, alarm or notification while recording: after
      the interruption the orb is usable again.

## 8. Error and edge states

- [ ] Revoke Microphone permission in system App info, reopen the keyboard
      and tap the orb: an inline card "Microphone permission needed" with
      **Grant microphone** appears; tapping it opens Orb and requests the
      permission. No crash.
- [ ] Remove all models (Settings → On-device models → Remove all, or remove
      the only pack in Models). Open the keyboard: a "No voice model yet" card
      with **Open Models** appears and the orb is disabled; tapping the button
      opens the Models tab.
- [ ] In Models, search `uk`, `french`, `zh`, `english`: results filter by pack
      name, language name and code. Clear search returns all 38 packs.
- [ ] Open a pack's detail sheet: languages are listed; installed languages
      can be pinned/unpinned; state and size are correct.
- [ ] Install a second pack: only one pack stays resident in the engine
      (previous pack is released when the language changes; no crash or
      out-of-memory on a 4 GB device).
- [ ] Remove a pack whose languages are pinned: its pins disappear and the
      active language falls back to another pinned language, or to NoModel if
      none remain.
- [ ] Corrupt an installed model file (rooted/debug build only, e.g.
      `adb shell run-as io.github.codingparsa.orb.debug truncate -s 100 files/models/en-ru-uk.tzf`):
      opening the keyboard surfaces an inline error card with **Open Models**
      / **Retry** instead of crashing.

## 9. Offline and privacy checks

- [ ] With at least one model and VAD installed, enable **airplane mode** and
      restart the phone. Dictation still works fully offline in several apps.
- [ ] Check battery/network usage (system Settings → Apps → Orb): there are
      no accounts, ads or analytics; network use occurs only during model
      downloads.
- [ ] Verify audio is not written to shared storage: no recordings appear in
      Files/audio folders or MediaStore.
- [ ] Settings → About Orb → **Licenses & notices** opens a dialog with the
      notices, full GPL-3.0 text and Outfit OFL-1.1 text; **Source code** and
      **TinyASR engine** links open the browser.

## 10. Persistence and reboot

- [ ] Reboot the phone. Pinned languages, active language, auto-stop choice,
      theme and haptics toggle are preserved; Orb Voice can be re-selected as
      keyboard; installed models are still listed as Installed.
- [ ] After a reboot, the keyboard appears when focusing an editable field
      with Orb Voice selected (default keyboard behavior on Android 10+).
- [ ] Rotate the phone while the keyboard is idle and while the language fan
      is open: no crash; arc stays usable.

## 11. Device matrix (optional, if more than one device is available)

Test at least one **Android 8–10** device if possible, because API 26–29 have
different IME and storage behaviors (DownloadManager, navigation bar contrast,
window insets).

## Results

| Field | Value |
| --- | --- |
| Tester | |
| Date | |
| Device / model | |
| Android version / build | |
| APK SHA-256 verified | yes / no |
| Sections 1–10 passed | |
| Failures / notes | |

For any failure, please open a GitHub issue on
[`coding-parsa/orb-voice`](https://github.com/coding-parsa/orb-voice/issues) with
the device model, Android version, exact steps, what happened vs. expected, and
`adb logcat` output if possible.
